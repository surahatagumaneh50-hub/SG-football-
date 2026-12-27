package com.example.domain

import com.example.data.model.LineupPlayerDoc
import com.example.data.model.LiveEventType
import com.example.data.model.MatchEventDoc
import com.example.data.model.PlayerMatchRating
import kotlin.math.roundToInt

/**
 * Transparent, documented Player Rating Engine (0.0 - 10.0).
 * Ratings derive strictly from real recorded match events and lineup minutes — never arbitrary AI guesses.
 *
 * Documented formula:
 * - Starting baseline: 6.2
 * - Goal: +1.1 (Penalty goal: +0.75, Own goal: -0.9)
 * - Assist: +0.65
 * - Yellow card: -0.35 (Second yellow / Red card: -1.4)
 * - Minutes played bonus: +0.1 per 30 minutes (max +0.3)
 * - Goalkeeper clean sheet bonus (when opposing team scored 0 and >= 45 min): +0.6
 * - Clamped strictly to [1.0, 10.0] and rounded to 1 decimal place.
 */
object PlayerRatingEngine {

    const val FORMULA_SUMMARY = "Base 6.2 · Goal +1.1 (Pen +0.75 / OG -0.9) · Assist +0.65 · Yellow -0.35 · Red -1.4 · Mins +0.1/30' · GK CS +0.6"

    fun computeRatings(
        events: List<MatchEventDoc>,
        lineupPlayers: List<LineupPlayerDoc>,
        homeShort: String,
        awayShort: String,
        homeScore: Int,
        awayScore: Int,
        matchMinute: Int,
        adminOverrides: Map<String, Double> = emptyMap()
    ): List<PlayerMatchRating> {
        val activeEvents = events.filter { it.verificationStatus != "REVERSED" }
        if (activeEvents.isEmpty() && lineupPlayers.isEmpty()) return emptyList()

        data class Acc(
            val id: String,
            var name: String,
            var side: String,
            var shirt: Int,
            var pos: String,
            var minutes: Int,
            var goals: Int = 0,
            var penGoals: Int = 0,
            var ownGoals: Int = 0,
            var assists: Int = 0,
            var yellows: Int = 0,
            var reds: Int = 0
        )

        val map = LinkedHashMap<String, Acc>()
        lineupPlayers.forEach { lp ->
            val key = lp.playerId.ifBlank { lp.fullName.lowercase() }
            val startMin = if (lp.role == "STARTING_XI") 0 else if (lp.subbedOnMinute >= 0) lp.subbedOnMinute.toInt() else matchMinute
            val endMin = if (lp.subbedOffMinute >= 0) lp.subbedOffMinute.toInt() else matchMinute.coerceAtLeast(startMin)
            val mins = (endMin - startMin).coerceIn(0, 130)
            if (lp.role == "STARTING_XI" || lp.subbedOnMinute >= 0) {
                map[key] = Acc(
                    id = lp.playerId.ifBlank { key },
                    name = lp.fullName,
                    side = lp.teamSide.uppercase(),
                    shirt = lp.shirtNumber.toInt(),
                    pos = lp.primaryPosition.ifBlank { lp.assignedPosition.ifBlank { "MID" } },
                    minutes = mins
                )
            }
        }

        fun getOrAdd(id: String, name: String, side: String): Acc {
            val key = id.ifBlank { name.lowercase() }
            return map.getOrPut(key) {
                Acc(
                    id = id.ifBlank { key },
                    name = name,
                    side = side.uppercase(),
                    shirt = 0,
                    pos = "MID",
                    minutes = matchMinute.coerceAtLeast(1)
                )
            }
        }

        activeEvents.forEach { ev ->
            val t = LiveEventType.fromRaw(ev.eventType)
            if (ev.playerName.isBlank()) return@forEach
            val acc = getOrAdd(ev.playerId, ev.playerName, ev.teamSide)
            when (t) {
                LiveEventType.OWN_GOAL -> acc.ownGoals += 1
                LiveEventType.PENALTY_GOAL -> acc.penGoals += 1
                LiveEventType.GOAL,
                LiveEventType.FREE_KICK_GOAL,
                LiveEventType.HEADER_GOAL,
                LiveEventType.COUNTER_ATTACK_GOAL,
                LiveEventType.OTHER_GOAL,
                LiveEventType.EXTRA_TIME_GOAL -> acc.goals += 1
                LiveEventType.YELLOW_CARD -> acc.yellows += 1
                LiveEventType.SECOND_YELLOW, LiveEventType.RED_CARD -> acc.reds += 1
                else -> {}
            }
            if (ev.assistPlayerName.isNotBlank() && t.isGoal && t != LiveEventType.OWN_GOAL) {
                val ast = getOrAdd(ev.assistPlayerId, ev.assistPlayerName, ev.teamSide)
                ast.assists += 1
            }
        }

        val rawList = map.values.map { a ->
            val notes = mutableListOf<String>()
            var score = 6.2
            if (a.goals > 0) {
                score += a.goals * 1.1
                notes.add("${a.goals}G")
            }
            if (a.penGoals > 0) {
                score += a.penGoals * 0.75
                notes.add("${a.penGoals}PG")
            }
            if (a.ownGoals > 0) {
                score -= a.ownGoals * 0.9
                notes.add("${a.ownGoals}OG")
            }
            if (a.assists > 0) {
                score += a.assists * 0.65
                notes.add("${a.assists}A")
            }
            if (a.yellows > 0) {
                score -= a.yellows * 0.35
                notes.add("${a.yellows}YC")
            }
            if (a.reds > 0) {
                score -= a.reds * 1.4
                notes.add("${a.reds}RC")
            }
            val minBonus = ((a.minutes / 30) * 0.1).coerceAtMost(0.3)
            score += minBonus

            val conceded = if (a.side == "HOME") awayScore else homeScore
            if (a.pos.equals("GK", true) && conceded == 0 && a.minutes >= 45) {
                score += 0.6
                notes.add("CS")
            }

            val overrideVal = adminOverrides[a.id]
            val finalScore = ((overrideVal ?: score).coerceIn(1.0, 10.0) * 10.0).roundToInt() / 10.0
            PlayerMatchRating(
                playerId = a.id,
                playerName = a.name,
                teamSide = a.side,
                teamShort = if (a.side == "HOME") homeShort else awayShort,
                shirtNumber = a.shirt,
                position = a.pos,
                rating = finalScore,
                minutesPlayed = a.minutes,
                goals = a.goals + a.penGoals,
                assists = a.assists,
                yellowCards = a.yellows,
                redCards = a.reds,
                breakdownNote = if (notes.isEmpty()) "Baseline (${a.minutes}')" else notes.joinToString(" · "),
                isAdminOverride = overrideVal != null
            )
        }.sortedByDescending { it.rating }

        val topRating = rawList.firstOrNull()?.rating ?: 0.0
        return rawList.mapIndexed { idx, r ->
            r.copy(isManOfTheMatch = idx == 0 && topRating >= 6.8)
        }
    }
}
