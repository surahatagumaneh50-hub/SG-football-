package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object FantasyCompetitionStatuses {
    const val DRAFT = "DRAFT"
    const val UPCOMING = "UPCOMING"
    const val REGISTRATION_OPEN = "REGISTRATION_OPEN"
    const val ACTIVE = "ACTIVE"
    const val LOCKED = "LOCKED"
    const val PAUSED = "PAUSED"
    const val COMPLETED = "COMPLETED"
    const val ARCHIVED = "ARCHIVED"

    val all = listOf(DRAFT, UPCOMING, REGISTRATION_OPEN, ACTIVE, LOCKED, PAUSED, COMPLETED, ARCHIVED)
}

object FantasyGameweekStatuses {
    const val UPCOMING = "UPCOMING"
    const val OPEN = "OPEN"
    const val LOCKED = "LOCKED"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val SCORING = "SCORING"
    const val CALCULATING = "CALCULATING"
    const val COMPLETED = "COMPLETED"
    const val CORRECTED = "CORRECTED"

    val all = listOf(UPCOMING, OPEN, LOCKED, IN_PROGRESS, CALCULATING, COMPLETED, CORRECTED)
    val lockedSet = setOf(LOCKED, IN_PROGRESS, SCORING, CALCULATING, COMPLETED, CORRECTED)
}

object FantasyCompetitionTypes {
    val all = listOf(
        "LALIGA" to "LaLiga",
        "PREMIER_LEAGUE" to "Premier League",
        "CHAMPIONS_LEAGUE" to "Champions League",
        "WORLD_CUP" to "World Cup",
        "INTERNATIONAL" to "International",
        "NATIONAL_LEAGUE" to "National League",
        "CUSTOM" to "Custom",
        "PRIVATE" to "Private"
    )

    fun label(code: String): String = all.firstOrNull { it.first == code }?.second ?: code
}

@Keep
@IgnoreExtraProperties
data class FantasyCompetitionDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortCode: String = "",
    val logoUrl: String = "",
    val country: String = "",
    val competitionType: String = "CUSTOM",
    val season: String = "2026/27",
    val linkedCompetitionId: String = "",
    val status: String = FantasyCompetitionStatuses.ACTIVE,
    val visibility: String = "PUBLIC", // PUBLIC, PRIVATE, INVITE_ONLY
    val budget: Double = 100.0,
    val squadSize: Long = 15L,
    val maxSquadSize: Long = 15L,
    val maxGk: Long = 2L,
    val maxDef: Long = 5L,
    val maxMid: Long = 5L,
    val maxFwd: Long = 3L,
    val maxPlayersPerTeam: Long = 3L,
    val freeTransfersPerGw: Long = 1L,
    val transferHitPoints: Long = -4L,
    val autoSubsEnabled: Boolean = true,
    val currentGameweek: Long = 1L,
    val participantCount: Long = 0L,
    val startDate: String = "",
    val endDate: String = "",
    val registrationDeadline: String = "",
    val ownerId: String = "",
    val adminUids: List<String> = emptyList(),
    val description: String = "Free entertainment-only Fantasy Football. Earn XP & digital badges — no gambling, betting, deposits, or cash prizes.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveSquadSize(): Int = (if (squadSize > 0L) squadSize else maxSquadSize).coerceIn(11L, 15L).toInt()
    fun effectiveBudget(): Double = if (budget > 0.0) budget else 100.0
}

@Keep
@IgnoreExtraProperties
data class FantasyGameweekDoc(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val gameweekNumber: Long = 1L,
    val label: String = "Gameweek 1",
    val status: String = FantasyGameweekStatuses.OPEN,
    val scoringStatus: String = "PENDING", // PENDING, CALCULATING, COMPLETED, CORRECTED
    val startDate: String = "",
    val endDate: String = "",
    val deadlineLabel: String = "",
    val deadlineAt: Timestamp? = null,
    val fixtureMatchIds: List<String> = emptyList(),
    val resultsPublished: Boolean = false,
    val snapshotTaken: Boolean = false,
    val lastCalculatedVersion: Long = 0L,
    val lastCalculatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isLocked: Boolean
        get() {
            if (status in FantasyGameweekStatuses.lockedSet) return true
            val dMs = deadlineAt?.toDate()?.time
            return dMs != null && System.currentTimeMillis() > dMs
        }
}

@Keep
@IgnoreExtraProperties
data class FantasyScoringRulesDoc(
    @DocumentId val id: String = "default",
    val appearancePoints: Long = 2L,
    val appearanceUnder60Points: Long = 1L,
    val appearance60PlusPoints: Long = 2L,
    val goalFwdPoints: Long = 4L,
    val goalMidPoints: Long = 5L,
    val goalDefGkPoints: Long = 6L,
    val goalDefPoints: Long = 6L,
    val goalGkPoints: Long = 10L,
    val assistPoints: Long = 3L,
    val cleanSheetDefGkPoints: Long = 4L,
    val cleanSheetMidPoints: Long = 1L,
    val savesPerPoint: Long = 3L,
    val penaltySavePoints: Long = 5L,
    val yellowCardPoints: Long = -1L,
    val redCardPoints: Long = -3L,
    val ownGoalPoints: Long = -2L,
    val penaltyMissedPoints: Long = -2L,
    val goalsConcededPerPenalty: Long = 2L,
    val goalsConcededPenaltyPoints: Long = -1L,
    val tacklesPerPoint: Long = 0L,
    val interceptionsPerPoint: Long = 0L,
    val bonusPointsEnabled: Boolean = true,
    val potmBonusPoints: Long = 3L,
    val captainMultiplier: Long = 2L,
    val viceCaptainFallbackMultiplier: Long = 2L,
    val version: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyTeamDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerDisplayName: String = "",
    val ownerCountryCode: String = "",
    val competitionId: String = "",
    val competitionName: String = "",
    val competitionType: String = "CUSTOM",
    val teamName: String = "",
    val formation: String = "4-3-3",
    val playerIds: List<String> = emptyList(),
    val startingXiIds: List<String> = emptyList(),
    val benchOrderIds: List<String> = emptyList(),
    val playerNames: Map<String, String> = emptyMap(),
    val playerPositions: Map<String, String> = emptyMap(),
    val playerTeamIds: Map<String, String> = emptyMap(),
    val playerPrices: Map<String, Double> = emptyMap(),
    val captainPlayerId: String = "",
    val viceCaptainPlayerId: String = "",
    val budgetUsed: Double = 0.0,
    val budgetRemaining: Double = 100.0,
    val freeTransfersRemaining: Long = 1L,
    val transfersUsedThisGw: Long = 0L,
    val isDraft: Boolean = true,
    val totalPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val lastRank: Long = 0L,
    val currentRank: Long = 0L,
    val lastGameweekScored: Long = 0L,
    val lastScoreExplanation: String = "",
    val submittedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveStartingXi(): List<String> =
        if (startingXiIds.isNotEmpty()) startingXiIds.filter { it in playerIds }
        else playerIds.take(11)

    fun effectiveBenchOrder(): List<String> {
        val xiSet = effectiveStartingXi().toSet()
        val ordered = benchOrderIds.filter { it in playerIds && it !in xiSet }
        val extras = playerIds.filter { it !in xiSet && it !in ordered }
        return ordered + extras
    }
}

@Keep
@IgnoreExtraProperties
data class FantasyPlayerPointDoc(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val gameweekId: String = "",
    val gameweekNumber: Long = 1L,
    val matchId: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val teamId: String = "",
    val position: String = "MID",
    val played: Boolean = true,
    val minutesPlayed: Long = 0L,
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
    val potm: Boolean = false,
    val pointsTotal: Long = 0L,
    val explanation: String = "",
    val version: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyPlayerPriceDoc(
    @DocumentId val id: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val position: String = "MID",
    val price: Double = 6.0, // Virtual credits only
    val previousPrice: Double = 6.0,
    val availability: String = "AVAILABLE", // AVAILABLE, DOUBTFUL, INJURED, SUSPENDED
    val availabilityNote: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyTransferDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val teamId: String = "",
    val competitionId: String = "",
    val gameweekNumber: Long = 1L,
    val playerOutId: String = "",
    val playerOutName: String = "",
    val playerOutPrice: Double = 0.0,
    val playerInId: String = "",
    val playerInName: String = "",
    val playerInPrice: Double = 0.0,
    val wasFreeTransfer: Boolean = true,
    val pointPenalty: Long = 0L,
    val status: String = "COMPLETED", // PENDING, COMPLETED, CANCELLED, REVERSED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyScoringTransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val teamId: String = "",
    val competitionId: String = "",
    val gameweekId: String = "",
    val gameweekNumber: Long = 1L,
    val playerId: String = "",
    val playerName: String = "",
    val matchId: String = "",
    val eventType: String = "", // APPEARANCE, GOAL, ASSIST, CLEAN_SHEET, SAVES, PEN_SAVE, CARD, OG, PEN_MISS, BONUS, POTM, CAPTAIN_BONUS, AUTO_SUB, CORRECTION
    val points: Long = 0L,
    val explanation: String = "",
    val version: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyPrivateLeagueDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val competitionId: String = "global",
    val competitionName: String = "SG Global Fantasy",
    val ownerId: String = "",
    val ownerName: String = "",
    val inviteCodeHash: String = "",
    val inviteCodeSalt: String = "",
    val inviteCodeHint: String = "",
    val inviteCodeExpiresAtMs: Long = 0L,
    val inviteRevoked: Boolean = false,
    val requiresApproval: Boolean = false,
    val maxMembers: Long = 50L,
    val memberUids: List<String> = emptyList(),
    val status: String = "ACTIVE", // ACTIVE, CLOSED, ARCHIVED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isInviteActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        status == "ACTIVE" && !inviteRevoked && inviteCodeHash.isNotBlank() &&
            (inviteCodeExpiresAtMs == 0L || nowMs <= inviteCodeExpiresAtMs)
}

@Keep
@IgnoreExtraProperties
data class FantasyLeagueMemberDoc(
    @DocumentId val id: String = "",
    val leagueId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val role: String = "MEMBER", // OWNER, ADMIN, MEMBER
    val status: String = "APPROVED", // PENDING, APPROVED, REMOVED
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyGameweekSnapshotDoc(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val userId: String = "",
    val competitionId: String = "",
    val gameweekId: String = "",
    val gameweekNumber: Long = 1L,
    val teamName: String = "",
    val formation: String = "4-3-3",
    val playerIds: List<String> = emptyList(),
    val startingXiIds: List<String> = emptyList(),
    val benchOrderIds: List<String> = emptyList(),
    val captainPlayerId: String = "",
    val viceCaptainPlayerId: String = "",
    val autoSubsApplied: List<String> = emptyList(),
    val lockedPoints: Long = 0L,
    @ServerTimestamp val lockedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyAuditLogDoc(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val targetType: String = "", // COMPETITION, GAMEWEEK, RULES, PLAYER_PRICE, SCORING, LEAGUE, TEAM
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyLeaderboardDoc(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val scope: String = "GLOBAL", // GLOBAL, WEEKLY, COUNTRY, COMPETITION, PRIVATE, FRIENDS, MONTHLY, SEASON
    val scopeKey: String = "",
    val entries: List<FantasyLeaderboardRow> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyLeaderboardRow(
    val userId: String = "",
    val teamId: String = "",
    val displayName: String = "",
    val teamName: String = "",
    val countryCode: String = "",
    val points: Long = 0L,
    val weeklyPoints: Long = 0L,
    val rank: Long = 0L,
    val previousRank: Long = 0L
) {
    val rankDelta: Long get() = if (previousRank > 0L) previousRank - rank else 0L
}

data class FantasyUserStats(
    val totalPoints: Long = 0L,
    val averageGwPoints: Double = 0.0,
    val bestGameweekPoints: Long = 0L,
    val gameweeksPlayed: Int = 0,
    val overallRank: Long = 0L,
    val totalTransfers: Int = 0,
    val squadValueUsed: Double = 0.0,
    val budgetRemaining: Double = 100.0,
    val captainName: String = "",
    val captainPoints: Long = 0L
)

data class FantasyPlayerAnalytics(
    val playerId: String,
    val playerName: String,
    val position: String,
    val teamId: String,
    val price: Double,
    val totalPoints: Long,
    val lastGwPoints: Long,
    val goals: Long,
    val assists: Long,
    val cleanSheets: Long,
    val selectedByPct: Double,
    val valuePerCredit: Double,
    val hasConfirmedStats: Boolean
)

data class FormationSpec(
    val code: String,
    val gk: Int = 1,
    val def: Int,
    val mid: Int,
    val fwd: Int
) {
    val total: Int get() = gk + def + mid + fwd
}

object FantasyFormations {
    val all: List<FormationSpec> = listOf(
        FormationSpec("4-3-3", gk = 1, def = 4, mid = 3, fwd = 3),
        FormationSpec("4-4-2", gk = 1, def = 4, mid = 4, fwd = 2),
        FormationSpec("4-2-3-1", gk = 1, def = 4, mid = 5, fwd = 1),
        FormationSpec("3-4-3", gk = 1, def = 3, mid = 4, fwd = 3),
        FormationSpec("3-5-2", gk = 1, def = 3, mid = 5, fwd = 2),
        FormationSpec("4-1-4-1", gk = 1, def = 4, mid = 5, fwd = 1),
        FormationSpec("5-3-2", gk = 1, def = 5, mid = 3, fwd = 2),
        FormationSpec("5-4-1", gk = 1, def = 5, mid = 4, fwd = 1)
    )

    val allCodes: Set<String> = all.map { it.code }.toSet()

    fun byCode(code: String?): FormationSpec =
        all.firstOrNull { it.code == code } ?: all.first()

    fun normalizePosition(raw: String?): String = when (raw?.uppercase()) {
        "GK" -> "GK"
        "DEF", "RB", "LB", "CB", "RWB", "LWB" -> "DEF"
        "MID", "CDM", "CM", "CAM", "RM", "LM" -> "MID"
        "FWD", "RW", "LW", "ST", "CF", "SS" -> "FWD"
        else -> "MID"
    }

    /**
     * Checks if a set of outfield/GK position counts forms any legal Fantasy Starting XI formation.
     */
    fun isValidStartingXiCounts(gk: Int, def: Int, mid: Int, fwd: Int): Boolean =
        gk == 1 && def in 3..5 && mid in 2..5 && fwd in 1..3 && (gk + def + mid + fwd == 11)

    /**
     * Honest default virtual credit pricing based on position when no explicit admin price is stored.
     */
    fun defaultPriceForPosition(rawPosition: String?): Double = when (normalizePosition(rawPosition)) {
        "GK" -> 4.5
        "DEF" -> 5.0
        "MID" -> 6.5
        "FWD" -> 7.5
        else -> 6.0
    }
}

object FantasyAchievementIds {
    const val FIRST_FANTASY_TEAM = "first_fantasy_team"
    const val FIRST_GW_COMPLETED = "first_gw_completed"
    const val CAPTAIN_SUCCESS = "captain_success"
    const val TOP_10_GW = "top_10_gw"
    const val FIVE_CONSECUTIVE_GWS = "five_consecutive_gws"
    const val TOP_100_OVERALL = "top_100_overall"
    const val FANTASY_CHAMPION = "fantasy_champion"
    const val PRIVATE_LEAGUE_WINNER = "private_league_winner"
}
