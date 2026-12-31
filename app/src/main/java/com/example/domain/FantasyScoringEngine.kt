package com.example.domain

import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyPlayerPointDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyScoringTransactionDoc
import com.example.data.model.FantasyTeamDoc

data class FantasyMatchLineScore(
    val playerId: String,
    val playerName: String,
    val rawPosition: String,
    val teamId: String = "",
    val matchId: String = "",
    val played: Boolean,
    val minutesPlayed: Long = if (played) 90L else 0L,
    val goals: Long = 0L,
    val assists: Long = 0L,
    val cleanSheet: Boolean = false,
    val goalsConceded: Long = 0L,
    val saves: Long = 0L,
    val penaltySaves: Long = 0L,
    val yellowCards: Long = 0L,
    val redCards: Long = 0L,
    val ownGoals: Long = 0L,
    val penaltiesMissed: Long = 0L,
    val tackles: Long = 0L,
    val interceptions: Long = 0L,
    val bonusPoints: Long = 0L,
    val potm: Boolean = false
)

data class FantasyTeamScoreResult(
    val points: Long,
    val explanation: String,
    val activeXiIds: List<String> = emptyList(),
    val autoSubsApplied: List<String> = emptyList(),
    val effectiveCaptainId: String = "",
    val captainPointsAwarded: Long = 0L,
    val transactions: List<FantasyScoringTransactionDoc> = emptyList()
)

/**
 * Pure, deterministic, idempotent Fantasy Football scoring engine.
 * Entertainment / XP & digital badges only — no gambling or cash mechanics.
 */
object FantasyScoringEngine {

    fun calculatePlayerPoints(
        line: FantasyMatchLineScore,
        rules: FantasyScoringRulesDoc,
        version: Long = rules.version
    ): FantasyPlayerPointDoc {
        val pos = FantasyFormations.normalizePosition(line.rawPosition)
        val parts = mutableListOf<String>()
        var total = 0L

        val effectiveMinutes = if (!line.played) 0L else line.minutesPlayed.coerceAtLeast(0L)
        if (line.played) {
            val appPts = when {
                effectiveMinutes in 1L..59L -> rules.appearanceUnder60Points
                effectiveMinutes >= 60L -> rules.appearance60PlusPoints
                else -> rules.appearancePoints
            }
            total += appPts
            val minLabel = if (effectiveMinutes > 0L) " ${effectiveMinutes}'" else ""
            parts += "App$minLabel ${signed(appPts)}"
        }

        if (line.goals > 0L) {
            val perGoal = when (pos) {
                "FWD" -> rules.goalFwdPoints
                "MID" -> rules.goalMidPoints
                "DEF" -> rules.goalDefPoints
                "GK" -> rules.goalGkPoints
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

        if (line.played && line.cleanSheet && (effectiveMinutes == 0L || effectiveMinutes >= 60L)) {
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

        if (pos in setOf("GK", "DEF") && line.goalsConceded > 0L && rules.goalsConcededPerPenalty > 0L) {
            val gcBuckets = line.goalsConceded / rules.goalsConcededPerPenalty
            if (gcBuckets > 0L && rules.goalsConcededPenaltyPoints != 0L) {
                val pts = gcBuckets * rules.goalsConcededPenaltyPoints
                total += pts
                parts += "${line.goalsConceded}GC ${signed(pts)}"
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

        if (rules.tacklesPerPoint > 0L && line.tackles > 0L) {
            val pts = line.tackles / rules.tacklesPerPoint
            if (pts > 0L) {
                total += pts
                parts += "${line.tackles}Tck ${signed(pts)}"
            }
        }

        if (rules.interceptionsPerPoint > 0L && line.interceptions > 0L) {
            val pts = line.interceptions / rules.interceptionsPerPoint
            if (pts > 0L) {
                total += pts
                parts += "${line.interceptions}Int ${signed(pts)}"
            }
        }

        if (rules.bonusPointsEnabled && line.bonusPoints != 0L) {
            total += line.bonusPoints
            parts += "Bonus ${signed(line.bonusPoints)}"
        }

        if (rules.bonusPointsEnabled && line.potm && rules.potmBonusPoints != 0L) {
            total += rules.potmBonusPoints
            parts += "POTM ${signed(rules.potmBonusPoints)}"
        }

        return FantasyPlayerPointDoc(
            playerId = line.playerId,
            playerName = line.playerName,
            teamId = line.teamId,
            matchId = line.matchId,
            position = pos,
            played = line.played,
            minutesPlayed = effectiveMinutes,
            goals = line.goals,
            assists = line.assists,
            cleanSheet = line.cleanSheet,
            goalsConceded = line.goalsConceded,
            saves = line.saves,
            penaltySaves = line.penaltySaves,
            yellowCards = line.yellowCards,
            redCards = line.redCards,
            ownGoals = line.ownGoals,
            penaltiesMissed = line.penaltiesMissed,
            tackles = line.tackles,
            interceptions = line.interceptions,
            bonusPoints = line.bonusPoints,
            potm = line.potm,
            pointsTotal = total,
            explanation = if (parts.isEmpty()) "Did not play (0 pts)" else parts.joinToString(" · "),
            version = version
        )
    }

    /**
     * Resolves automatic bench substitutions while preserving a legal formation
     * (1 GK, 3–5 DEF, 2–5 MID, 1–3 FWD, total 11 players).
     */
    fun applyAutoSubstitutions(
        startingXiIds: List<String>,
        benchOrderIds: List<String>,
        playerPositions: Map<String, String>,
        playerPointsById: Map<String, FantasyPlayerPointDoc>,
        enabled: Boolean = true
    ): Pair<List<String>, List<String>> {
        if (!enabled || benchOrderIds.isEmpty()) return startingXiIds to emptyList()

        val activeXi = startingXiIds.toMutableList()
        val usedBench = mutableSetOf<String>()
        val logs = mutableListOf<String>()

        fun posOf(pid: String): String =
            FantasyFormations.normalizePosition(playerPointsById[pid]?.position ?: playerPositions[pid])

        fun played(pid: String): Boolean {
            val pp = playerPointsById[pid]
            return pp != null && (pp.played || pp.minutesPlayed > 0L)
        }

        fun countsFor(list: List<String>): IntArray {
            var gk = 0; var def = 0; var mid = 0; var fwd = 0
            list.forEach {
                when (posOf(it)) {
                    "GK" -> gk++
                    "DEF" -> def++
                    "MID" -> mid++
                    "FWD" -> fwd++
                }
            }
            return intArrayOf(gk, def, mid, fwd)
        }

        // First substitute GK -> GK if starting GK did not play
        val absentGks = activeXi.filter { posOf(it) == "GK" && !played(it) }
        absentGks.forEach { outId ->
            val subGk = benchOrderIds.firstOrNull { it !in usedBench && posOf(it) == "GK" && played(it) }
            if (subGk != null) {
                val idx = activeXi.indexOf(outId)
                if (idx >= 0) {
                    activeXi[idx] = subGk
                    usedBench += subGk
                    logs += "$outId -> $subGk (GK auto-sub)"
                }
            }
        }

        // Then substitute outfield non-players in bench priority order keeping legal formation
        val absentOutfield = activeXi.filter { posOf(it) != "GK" && !played(it) }
        absentOutfield.forEach { outId ->
            val candidate = benchOrderIds.firstOrNull { inId ->
                if (inId in usedBench || posOf(inId) == "GK" || !played(inId)) return@firstOrNull false
                val trial = activeXi.toMutableList()
                val idx = trial.indexOf(outId)
                if (idx < 0) return@firstOrNull false
                trial[idx] = inId
                val c = countsFor(trial)
                FantasyFormations.isValidStartingXiCounts(c[0], c[1], c[2], c[3])
            }
            if (candidate != null) {
                val idx = activeXi.indexOf(outId)
                if (idx >= 0) {
                    activeXi[idx] = candidate
                    usedBench += candidate
                    logs += "$outId -> $candidate (${posOf(outId)}→${posOf(candidate)})"
                }
            }
        }

        return activeXi to logs
    }

    fun calculateTeamGameweekPoints(
        team: FantasyTeamDoc,
        playerPointsById: Map<String, FantasyPlayerPointDoc>,
        rules: FantasyScoringRulesDoc,
        autoSubsEnabled: Boolean = true,
        gameweekId: String = "",
        gameweekNumber: Long = 1L,
        scoringVersion: Long = rules.version
    ): FantasyTeamScoreResult {
        val baseXi = team.effectiveStartingXi()
        val bench = team.effectiveBenchOrder()
        val (activeXi, autoSubs) = applyAutoSubstitutions(
            startingXiIds = baseXi,
            benchOrderIds = bench,
            playerPositions = team.playerPositions,
            playerPointsById = playerPointsById,
            enabled = autoSubsEnabled
        )

        val captainPlayed = playerPointsById[team.captainPlayerId]?.played == true
        val effectiveCaptainId = when {
            captainPlayed && team.captainPlayerId in activeXi -> team.captainPlayerId
            team.viceCaptainPlayerId in activeXi -> team.viceCaptainPlayerId
            else -> ""
        }
        val multiplier = if (effectiveCaptainId == team.captainPlayerId && team.captainPlayerId.isNotBlank()) {
            rules.captainMultiplier
        } else {
            rules.viceCaptainFallbackMultiplier
        }

        var total = 0L
        var captainAwarded = 0L
        val notes = mutableListOf<String>()
        val transactions = mutableListOf<FantasyScoringTransactionDoc>()

        activeXi.forEach { pid ->
            val pp = playerPointsById[pid]
            val base = pp?.pointsTotal ?: 0L
            val name = pp?.playerName ?: team.playerNames[pid] ?: pid
            val isCap = pid == effectiveCaptainId && pid.isNotBlank()
            val finalPts = if (isCap) base * multiplier else base
            total += finalPts

            if (pp != null) {
                transactions += FantasyScoringTransactionDoc(
                    id = "${team.id}_${gameweekId}_${pid}_v${scoringVersion}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128),
                    userId = team.userId,
                    teamId = team.id,
                    competitionId = team.competitionId,
                    gameweekId = gameweekId,
                    gameweekNumber = gameweekNumber,
                    playerId = pid,
                    playerName = name,
                    matchId = pp.matchId,
                    eventType = if (isCap) "CAPTAIN_BONUS" else "MATCH_POINTS",
                    points = finalPts,
                    explanation = if (isCap) "${pp.explanation} (x$multiplier)" else pp.explanation,
                    version = scoringVersion
                )
            }

            if (isCap && base != 0L) {
                captainAwarded = finalPts
                val tag = if (pid == team.captainPlayerId) "C" else "VC"
                notes += "$name ($tag x$multiplier): $finalPts"
            }
        }

        if (autoSubs.isNotEmpty()) {
            notes += "${autoSubs.size} auto-sub${if (autoSubs.size > 1) "s" else ""}"
        }

        val summary = if (notes.isEmpty()) {
            "Calculated from ${activeXi.size} active starters"
        } else {
            "${notes.joinToString(" · ")} (${activeXi.size} active XI)"
        }
        return FantasyTeamScoreResult(
            points = total,
            explanation = summary,
            activeXiIds = activeXi,
            autoSubsApplied = autoSubs,
            effectiveCaptainId = effectiveCaptainId,
            captainPointsAwarded = captainAwarded,
            transactions = transactions
        )
    }

    /**
     * Safe recalculation delta when an official gameweek score is corrected.
     * Prevents double-counting whether re-scoring the same GW or scoring a new GW.
     */
    fun computeUpdatedSeasonTotal(
        currentTotalPoints: Long,
        currentWeeklyPoints: Long,
        lastGameweekScored: Long,
        targetGameweekNumber: Long,
        newGameweekPoints: Long
    ): Long {
        val adjusted = if (lastGameweekScored == targetGameweekNumber) {
            currentTotalPoints - currentWeeklyPoints + newGameweekPoints
        } else {
            currentTotalPoints + newGameweekPoints
        }
        return adjusted.coerceAtLeast(0L)
    }

    private fun signed(v: Long): String = if (v >= 0) "+$v" else "$v"
}
