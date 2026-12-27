package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Non-gambling entertainment Match Predictions models.
 * Users earn points, badges, and leaderboard positions only — no betting, deposits, or monetary prizes.
 */
enum class PredictionOutcome(val label: String, val shortLabel: String) {
    HOME_WIN("Home Win", "1"),
    DRAW("Draw", "X"),
    AWAY_WIN("Away Win", "2");

    companion object {
        fun fromRaw(raw: String?): PredictionOutcome =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAW

        fun fromScore(home: Int, away: Int): PredictionOutcome = when {
            home > away -> HOME_WIN
            home < away -> AWAY_WIN
            else -> DRAW
        }
    }
}

enum class TotalGoalsCategory(val label: String) {
    UNDER_2("0–1 Goals"),
    TWO_TO_THREE("2–3 Goals"),
    FOUR_PLUS("4+ Goals");

    companion object {
        fun fromTotal(total: Int): TotalGoalsCategory = when {
            total <= 1 -> UNDER_2
            total <= 3 -> TWO_TO_THREE
            else -> FOUR_PLUS
        }

        fun fromRaw(raw: String?): TotalGoalsCategory? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class PredictionCalculationStatus(val label: String) {
    PENDING("Pending"),
    LOCKED("Locked"),
    SCORED("Scored"),
    VOID("Void / Cancelled");

    companion object {
        fun fromRaw(raw: String?): PredictionCalculationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class PredictionSettingsDoc(
    @DocumentId val id: String = "global",
    val predictionsEnabled: Boolean = true,
    val exactScorePoints: Long = 7L,
    val correctOutcomePoints: Long = 3L,
    val firstScorerPoints: Long = 2L,
    val bttsPoints: Long = 2L,
    val totalGoalsPoints: Long = 2L,
    val voidOnPostponed: Boolean = true,
    val eligibleCompetitionIds: List<String> = emptyList(), // empty = all eligible scheduled matches
    val lockMinutesBeforeKickoff: Long = 0L,
    val allowFirstScorer: Boolean = true,
    val allowBtts: Boolean = true,
    val allowTotalGoals: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PredictionDoc(
    @DocumentId val id: String = "",
    val predictionId: String = "",
    val userId: String = "",
    val username: String = "",
    val userPhotoUrl: String = "",
    val matchId: String = "",
    val tournamentId: String = "",
    val competitionName: String = "",
    val homeTeamName: String = "",
    val awayTeamName: String = "",
    val kickoffLabel: String = "",
    val kickoffEpochMillis: Long = 0L,
    val outcome: String = PredictionOutcome.DRAW.name,
    val predictedHomeScore: Long = 0L,
    val predictedAwayScore: Long = 0L,
    val firstScorerPrediction: String = "",
    val bttsPrediction: Boolean? = null,
    val totalGoalsCategory: String = "",
    val pointsAwarded: Long = 0L,
    val exactScoreHit: Boolean = false,
    val outcomeHit: Boolean = false,
    val calculationStatus: String = PredictionCalculationStatus.PENDING.name,
    val calculationVersion: Long = 0L,
    val locked: Boolean = false,
    val friendGroupTag: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    val lockedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveId: String get() = predictionId.ifBlank { id }
    val statusEnum: PredictionCalculationStatus get() = PredictionCalculationStatus.fromRaw(calculationStatus)
    val outcomeEnum: PredictionOutcome get() = PredictionOutcome.fromRaw(outcome)
}

@Keep
@IgnoreExtraProperties
data class PredictionResultDoc(
    @DocumentId val id: String = "",
    val predictionId: String = "",
    val userId: String = "",
    val matchId: String = "",
    val tournamentId: String = "",
    val officialHomeScore: Long = 0L,
    val officialAwayScore: Long = 0L,
    val officialFirstScorer: String = "",
    val points: Long = 0L,
    val outcomePoints: Long = 0L,
    val exactScoreBonusApplied: Boolean = false,
    val firstScorerHit: Boolean = false,
    val bttsHit: Boolean = false,
    val totalGoalsHit: Boolean = false,
    val calculationVersion: Long = 1L,
    @ServerTimestamp val calculatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PredictionCalculationLogDoc(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val matchLabel: String = "",
    val tournamentId: String = "",
    val officialScoreLabel: String = "",
    val predictionsProcessed: Long = 0L,
    val totalPointsAwarded: Long = 0L,
    val isRecalculation: Boolean = false,
    val calculationVersion: Long = 1L,
    val performedBy: String = "",
    val performedByName: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PredictionLeaderboardEntry(
    val position: Int,
    val userId: String,
    val username: String,
    val photoUrl: String,
    val totalPoints: Int,
    val totalPredictions: Int,
    val correctPredictions: Int,
    val exactScores: Int,
    val accuracyPercent: Int
)

data class PredictionAchievement(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val badgeColorHex: String
)

data class WeeklyChallengeItem(
    val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val target: Int,
    val rewardPointsLabel: String
)

/** Documented player rating breakdown (0.0 - 10.0) calculated from real match events & stats. */
data class PlayerMatchRating(
    val playerId: String,
    val playerName: String,
    val teamSide: String,
    val teamShort: String,
    val shirtNumber: Int,
    val position: String,
    val rating: Double,
    val minutesPlayed: Int,
    val goals: Int,
    val assists: Int,
    val yellowCards: Int,
    val redCards: Int,
    val isManOfTheMatch: Boolean = false,
    val breakdownNote: String = "",
    val isAdminOverride: Boolean = false
)
