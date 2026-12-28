package com.example.domain

import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyPlayerPointDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc

data class FantasyMatchLineScore(
    val playerId: String,
    val playerName: String,
    val rawPosition: String,
    val played: Boolean,
    val goals: Long = 0L,
    val assists: Long = 0L,
    val cleanSheet: Boolean = false,
    val saves: Long = 0L,
    val penaltySaves: Long = 0L,
    val yellowCards: Long = 0L,
    val redCards: Long = 0L,
    val ownGoals: Long = 0L,
    val penaltiesMissed: Long = 0L
)

data class FantasyTeamScoreResult(
    val points: Long,
    val explanation: String
)

/**
 * Pure, deterministic, idempotent Fantasy Football scoring engine.
 * Entertainment / XP & digital badges only — no gambling or cash mechanics.
 */
object FantasyScoringEngine {

    fun calculatePlayerPoints(
        line: FantasyMatchLineScore,
        rules: FantasyScoringRulesDoc
    ): FantasyPlayerPointDoc {
        val pos = FantasyFormations.normalizePosition(line.rawPosition)
        val parts = mutableListOf<String>()
        var total = 0L

        if (line.played) {
            total += rules.appearancePoints
            parts += "App ${signed(rules.appearancePoints)}"
        }

        if (line.goals > 0L) {
            val perGoal = when (pos) {
                "FWD" -> rules.goalFwdPoints
                "MID" -> rules.goalMidPoints
                else -> rules.goalDefGkPoints
            }
            val pts = line.goals * perGoal
            total += pts
            parts += "${line.goals}G ${signed(pts)}"
        }

        if (line.assists > 0L) {
            val pts = line.assists * rules.assistPoints
            total += pts
            parts += "${line.assists}A ${signed(pts)}"
        }

        if (line.played && line.cleanSheet) {
            val cs = when (pos) {
                "GK", "DEF" -> rules.cleanSheetDefGkPoints
                "MID" -> rules.cleanSheetMidPoints
                else -> 0L
            }
            if (cs != 0L) {
                total += cs
                parts += "CS ${signed(cs)}"
            }
        }

        if (pos == "GK" && line.saves > 0L && rules.savesPerPoint > 0L) {
            val pts = line.saves / rules.savesPerPoint
            if (pts > 0L) {
                total += pts
                parts += "${line.saves}Sv ${signed(pts)}"
            }
        }

        if (line.penaltySaves > 0L) {
            val pts = line.penaltySaves * rules.penaltySavePoints
            total += pts
            parts += "${line.penaltySaves}PenSv ${signed(pts)}"
        }

        if (line.yellowCards > 0L) {
            val pts = line.yellowCards * rules.yellowCardPoints
            total += pts
            parts += "${line.yellowCards}YC ${signed(pts)}"
        }

        if (line.redCards > 0L) {
            val pts = line.redCards * rules.redCardPoints
            total += pts
            parts += "${line.redCards}RC ${signed(pts)}"
        }

        if (line.ownGoals > 0L) {
            val pts = line.ownGoals * rules.ownGoalPoints
            total += pts
            parts += "${line.ownGoals}OG ${signed(pts)}"
        }

        if (line.penaltiesMissed > 0L) {
            val pts = line.penaltiesMissed * rules.penaltyMissedPoints
            total += pts
            parts += "${line.penaltiesMissed}PenMiss ${signed(pts)}"
        }

        return FantasyPlayerPointDoc(
            playerId = line.playerId,
            playerName = line.playerName,
            position = pos,
            played = line.played,
            goals = line.goals,
            assists = line.assists,
            cleanSheet = line.cleanSheet,
            saves = line.saves,
            penaltySaves = line.penaltySaves,
            yellowCards = line.yellowCards,
            redCards = line.redCards,
            ownGoals = line.ownGoals,
            penaltiesMissed = line.penaltiesMissed,
            pointsTotal = total,
            explanation = if (parts.isEmpty()) "Did not play (0 pts)" else parts.joinToString(" · ")
        )
    }

    fun calculateTeamGameweekPoints(
        team: FantasyTeamDoc,
        playerPointsById: Map<String, FantasyPlayerPointDoc>,
        rules: FantasyScoringRulesDoc
    ): FantasyTeamScoreResult {
        var total = 0L
        val notes = mutableListOf<String>()

        val captainPlayed = playerPointsById[team.captainPlayerId]?.played == true
        val effectiveCaptainId = if (captainPlayed) team.captainPlayerId else team.viceCaptainPlayerId
        val multiplier = if (captainPlayed) rules.captainMultiplier else rules.viceCaptainFallbackMultiplier

        team.playerIds.forEach { pid ->
            val pp = playerPointsById[pid]
            val base = pp?.pointsTotal ?: 0L
            if (pid == effectiveCaptainId && pid.isNotBlank() && base != 0L) {
                val boosted = base * multiplier
                total += boosted
                val tag = if (pid == team.captainPlayerId) "C" else "VC"
                val name = pp?.playerName ?: team.playerNames[pid] ?: pid
                notes += "$name ($tag x$multiplier): $boosted"
            } else {
                total += base
            }
        }

        val summary = if (notes.isEmpty()) {
            "Calculated from ${team.playerIds.size} squad players"
        } else {
            "${notes.joinToString(" · ")} (${team.playerIds.size} players)"
        }
        return FantasyTeamScoreResult(points = total, explanation = summary)
    }

    private fun signed(v: Long): String = if (v >= 0) "+$v" else "$v"
}
