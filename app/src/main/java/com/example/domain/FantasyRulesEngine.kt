package com.example.domain

import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyLeaderboardRow
import com.example.data.model.FantasyPlayerAnalytics
import com.example.data.model.FantasyPlayerPointDoc
import com.example.data.model.FantasyPlayerPriceDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.FantasyTransferDoc
import com.example.data.model.FantasyUserStats
import com.example.data.model.GlobalPlayerDoc
import kotlin.math.round

data class SquadValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val budgetUsed: Double = 0.0,
    val budgetRemaining: Double = 100.0,
    val gkCount: Int = 0,
    val defCount: Int = 0,
    val midCount: Int = 0,
    val fwdCount: Int = 0
)

data class TransferValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val isFreeTransfer: Boolean = true,
    val pointPenalty: Long = 0L,
    val newBudgetUsed: Double = 0.0,
    val newBudgetRemaining: Double = 100.0
)

/**
 * Pure domain validator for Fantasy Football squads, transfers, leaderboards, and analytics.
 * No fake stats: analytics are derived strictly from confirmed scoring records and global squads.
 */
object FantasyRulesEngine {

    fun resolvePlayerPrice(
        player: GlobalPlayerDoc?,
        priceOverrides: Map<String, FantasyPlayerPriceDoc>
    ): Double {
        if (player == null) return 6.0
        val override = priceOverrides[player.id]
        if (override != null && override.price in 3.0..20.0) return round1(override.price)
        return FantasyFormations.defaultPriceForPosition(player.position)
    }

    fun validateSquad(
        teamName: String,
        formationCode: String,
        selectedPlayerIds: List<String>,
        startingXiIds: List<String>,
        captainId: String,
        viceCaptainId: String,
        playersById: Map<String, GlobalPlayerDoc>,
        priceOverrides: Map<String, FantasyPlayerPriceDoc>,
        competition: FantasyCompetitionDoc,
        allowDraft: Boolean = false
    ): SquadValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val cleanName = teamName.trim()
        if (cleanName.length !in 2..40) errors += "Team name must be 2–40 characters."

        val uniqueIds = selectedPlayerIds.distinct()
        if (uniqueIds.size != selectedPlayerIds.size) errors += "Duplicate players are not allowed."

        val maxSquad = competition.effectiveSquadSize()
        if (selectedPlayerIds.size > maxSquad) errors += "Squad exceeds maximum of $maxSquad players."
        if (!allowDraft && selectedPlayerIds.size < 11) errors += "Select at least 11 players to submit your Starting XI."

        var gk = 0; var def = 0; var mid = 0; var fwd = 0
        var budgetUsed = 0.0
        val teamCounts = mutableMapOf<String, Int>()

        uniqueIds.forEach { pid ->
            val p = playersById[pid]
            val pos = FantasyFormations.normalizePosition(p?.position)
            when (pos) {
                "GK" -> gk++
                "DEF" -> def++
                "MID" -> mid++
                "FWD" -> fwd++
            }
            budgetUsed += resolvePlayerPrice(p, priceOverrides)
            val realTeamId = p?.effectiveTeamId().orEmpty()
            if (realTeamId.isNotBlank()) {
                teamCounts[realTeamId] = (teamCounts[realTeamId] ?: 0) + 1
            }
            val avail = priceOverrides[pid]?.availability ?: "AVAILABLE"
            if (avail == "INJURED" || avail == "SUSPENDED") {
                warnings += "${p?.fullName ?: pid} is marked $avail."
            }
        }

        budgetUsed = round1(budgetUsed)
        val budgetLimit = competition.effectiveBudget()
        val budgetRemaining = round1(budgetLimit - budgetUsed)

        if (budgetUsed > budgetLimit + 0.001) {
            errors += "Over budget: $budgetUsed / $budgetLimit credits."
        }

        if (gk > competition.maxGk.toInt()) errors += "Too many Goalkeepers (max ${competition.maxGk})."
        if (def > competition.maxDef.toInt()) errors += "Too many Defenders (max ${competition.maxDef})."
        if (mid > competition.maxMid.toInt()) errors += "Too many Midfielders (max ${competition.maxMid})."
        if (fwd > competition.maxFwd.toInt()) errors += "Too many Forwards (max ${competition.maxFwd})."

        teamCounts.forEach { (tid, count) ->
            if (count > competition.maxPlayersPerTeam.toInt()) {
                val tName = playersById.values.firstOrNull { it.effectiveTeamId() == tid }?.teamName?.ifBlank { tid } ?: tid
                errors += "Max ${competition.maxPlayersPerTeam} players allowed from $tName."
            }
        }

        if (!allowDraft && startingXiIds.size == 11) {
            val spec = FantasyFormations.byCode(formationCode)
            var xiGk = 0; var xiDef = 0; var xiMid = 0; var xiFwd = 0
            startingXiIds.forEach { pid ->
                when (FantasyFormations.normalizePosition(playersById[pid]?.position)) {
                    "GK" -> xiGk++
                    "DEF" -> xiDef++
                    "MID" -> xiMid++
                    "FWD" -> xiFwd++
                }
            }
            if (xiGk != spec.gk || xiDef != spec.def || xiMid != spec.mid || xiFwd != spec.fwd) {
                errors += "Starting XI must match $formationCode (${spec.gk} GK, ${spec.def} DEF, ${spec.mid} MID, ${spec.fwd} FWD)."
            }
        }

        if (!allowDraft) {
            if (captainId.isBlank() || captainId !in uniqueIds) {
                errors += "Choose a Captain from your selected players."
            }
            if (viceCaptainId.isNotBlank() && viceCaptainId == captainId) {
                errors += "Vice-Captain must be a different player than Captain."
            }
        }

        return SquadValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings,
            budgetUsed = budgetUsed,
            budgetRemaining = budgetRemaining,
            gkCount = gk,
            defCount = def,
            midCount = mid,
            fwdCount = fwd
        )
    }

    fun validateTransfer(
        team: FantasyTeamDoc,
        playerOutId: String,
        playerInId: String,
        playersById: Map<String, GlobalPlayerDoc>,
        priceOverrides: Map<String, FantasyPlayerPriceDoc>,
        competition: FantasyCompetitionDoc,
        currentGameweek: FantasyGameweekDoc?
    ): TransferValidationResult {
        val errors = mutableListOf<String>()

        if (currentGameweek != null && currentGameweek.isLocked) {
            errors += "Transfers are locked — Gameweek ${currentGameweek.gameweekNumber} deadline has passed."
        }
        if (playerOutId.isBlank() || playerOutId !in team.playerIds) {
            errors += "Select a player currently in your squad to transfer out."
        }
        if (playerInId.isBlank()) {
            errors += "Select an incoming player."
        }
        if (playerInId == playerOutId) {
            errors += "Incoming player must differ from outgoing player."
        }
        if (playerInId in team.playerIds) {
            errors += "That player is already in your squad."
        }

        val outPlayer = playersById[playerOutId]
        val inPlayer = playersById[playerInId]
        val outPos = FantasyFormations.normalizePosition(outPlayer?.position ?: team.playerPositions[playerOutId])
        val inPos = FantasyFormations.normalizePosition(inPlayer?.position)
        if (outPlayer != null && inPlayer != null && outPos != inPos) {
            errors += "Transfer must match position ($outPos → $inPos not allowed)."
        }

        val newSquadIds = team.playerIds.map { if (it == playerOutId) playerInId else it }
        val newTeamCounts = mutableMapOf<String, Int>()
        var newBudgetUsed = 0.0
        newSquadIds.forEach { pid ->
            val p = playersById[pid]
            val price = resolvePlayerPrice(p, priceOverrides)
            newBudgetUsed += price
            val tid = p?.effectiveTeamId().orEmpty()
            if (tid.isNotBlank()) newTeamCounts[tid] = (newTeamCounts[tid] ?: 0) + 1
        }
        newBudgetUsed = round1(newBudgetUsed)
        val limit = competition.effectiveBudget()
        val remaining = round1(limit - newBudgetUsed)

        if (newBudgetUsed > limit + 0.001) {
            errors += "Insufficient budget: $newBudgetUsed / $limit credits."
        }

        val inTeamId = inPlayer?.effectiveTeamId().orEmpty()
        if (inTeamId.isNotBlank() && (newTeamCounts[inTeamId] ?: 0) > competition.maxPlayersPerTeam.toInt()) {
            errors += "Max ${competition.maxPlayersPerTeam} players allowed from ${inPlayer?.teamName?.ifBlank { inTeamId } ?: inTeamId}."
        }

        val isFree = team.freeTransfersRemaining > 0L
        val penalty = if (isFree) 0L else competition.transferHitPoints

        return TransferValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            isFreeTransfer = isFree,
            pointPenalty = penalty,
            newBudgetUsed = newBudgetUsed,
            newBudgetRemaining = remaining
        )
    }

    /**
     * Ranks teams with consistent tie-breaking: points desc -> weeklyPoints desc -> alphabetical team name.
     */
    fun buildLeaderboardRows(
        teams: List<FantasyTeamDoc>,
        useWeeklyPoints: Boolean = false
    ): List<FantasyLeaderboardRow> {
        val sorted = teams.sortedWith(
            compareByDescending<FantasyTeamDoc> { if (useWeeklyPoints) it.weeklyPoints else it.totalPoints }
                .thenByDescending { it.weeklyPoints }
                .thenBy { it.teamName.lowercase() }
        )
        var lastPts = Long.MIN_VALUE
        var currentRank = 0L
        return sorted.mapIndexed { idx, t ->
            val pts = if (useWeeklyPoints) t.weeklyPoints else t.totalPoints
            if (pts != lastPts) {
                currentRank = (idx + 1).toLong()
                lastPts = pts
            }
            FantasyLeaderboardRow(
                userId = t.userId,
                teamId = t.id,
                displayName = t.ownerDisplayName.ifBlank { "Manager" },
                teamName = t.teamName,
                countryCode = t.ownerCountryCode,
                points = pts,
                weeklyPoints = t.weeklyPoints,
                rank = currentRank,
                previousRank = t.lastRank
            )
        }
    }

    fun computeUserStats(
        team: FantasyTeamDoc?,
        allTeams: List<FantasyTeamDoc>,
        transfers: List<FantasyTransferDoc>,
        playerPoints: List<FantasyPlayerPointDoc>
    ): FantasyUserStats {
        if (team == null) return FantasyUserStats()
        val myGws = maxOf(team.lastGameweekScored.toInt(), 0)
        val avg = if (myGws > 0) round1(team.totalPoints.toDouble() / myGws.toDouble()) else 0.0
        val ranked = buildLeaderboardRows(allTeams)
        val myRank = ranked.firstOrNull { it.teamId == team.id }?.rank ?: 0L
        val capName = team.playerNames[team.captainPlayerId].orEmpty()
        val capPts = playerPoints.filter { it.playerId == team.captainPlayerId }.maxOfOrNull { it.pointsTotal } ?: 0L
        return FantasyUserStats(
            totalPoints = team.totalPoints,
            averageGwPoints = avg,
            bestGameweekPoints = team.weeklyPoints,
            gameweeksPlayed = myGws,
            overallRank = myRank,
            totalTransfers = transfers.count { it.teamId == team.id && it.status == "COMPLETED" },
            squadValueUsed = team.budgetUsed,
            budgetRemaining = team.budgetRemaining,
            captainName = capName,
            captainPoints = capPts
        )
    }

    fun buildPlayerAnalytics(
        globalPlayers: List<GlobalPlayerDoc>,
        allTeams: List<FantasyTeamDoc>,
        playerPoints: List<FantasyPlayerPointDoc>,
        priceOverrides: Map<String, FantasyPlayerPriceDoc>
    ): List<FantasyPlayerAnalytics> {
        val totalTeams = allTeams.size.coerceAtLeast(1)
        val selectedCounts = mutableMapOf<String, Int>()
        allTeams.forEach { t -> t.playerIds.distinct().forEach { pid -> selectedCounts[pid] = (selectedCounts[pid] ?: 0) + 1 } }
        val pointsByPlayer = playerPoints.groupBy { it.playerId }

        return globalPlayers.map { p ->
            val records = pointsByPlayer[p.id].orEmpty()
            val price = resolvePlayerPrice(p, priceOverrides)
            val totalPts = records.sumOf { it.pointsTotal }
            val lastPts = records.maxByOrNull { it.gameweekNumber }?.pointsTotal ?: 0L
            val selPct = if (allTeams.isEmpty()) 0.0 else round1((selectedCounts[p.id] ?: 0) * 100.0 / totalTeams)
            FantasyPlayerAnalytics(
                playerId = p.id,
                playerName = p.fullName,
                position = FantasyFormations.normalizePosition(p.position),
                teamId = p.effectiveTeamId(),
                price = price,
                totalPoints = totalPts,
                lastGwPoints = lastPts,
                goals = records.sumOf { it.goals },
                assists = records.sumOf { it.assists },
                cleanSheets = records.count { it.cleanSheet }.toLong(),
                selectedByPct = selPct,
                valuePerCredit = if (price > 0.0 && records.isNotEmpty()) round1(totalPts / price) else 0.0,
                hasConfirmedStats = records.isNotEmpty()
            )
        }.sortedWith(compareByDescending<FantasyPlayerAnalytics> { it.totalPoints }.thenByDescending { it.selectedByPct }.thenBy { it.playerName })
    }

    private fun round1(v: Double): Double = round(v * 10.0) / 10.0
}
