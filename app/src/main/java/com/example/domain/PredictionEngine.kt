package com.example.domain

import com.example.data.model.MatchStatus
import com.example.data.model.PredictionAchievement
import com.example.data.model.PredictionCalculationStatus
import com.example.data.model.PredictionDoc
import com.example.data.model.PredictionLeaderboardEntry
import com.example.data.model.PredictionOutcome
import com.example.data.model.PredictionSettingsDoc
import com.example.data.model.TotalGoalsCategory
import com.example.data.model.WeeklyChallengeItem

/**
 * Pure deterministic Match Predictions scoring engine.
 * Exact score awards exactScorePoints INSTEAD of ordinary outcome points (never double-counted).
 * Non-gambling entertainment scoring only: points, badges, and leaderboard rankings.
 */
object PredictionEngine {

    data class ScoreBreakdown(
        val totalPoints: Long,
        val outcomeHit: Boolean,
        val exactScoreHit: Boolean,
        val firstScorerHit: Boolean,
        val bttsHit: Boolean,
        val totalGoalsHit: Boolean,
        val resultComponentPoints: Long
    )

    fun deterministicPredictionId(userId: String, matchId: String): String {
        val cleanUser = userId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val cleanMatch = matchId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "${cleanUser}__${cleanMatch}".take(128)
    }

    fun isPredictionLocked(
        prediction: PredictionDoc?,
        matchStatus: MatchStatus,
        kickoffEpochMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        lockBeforeMinutes: Long = 0L
    ): Boolean {
        if (prediction?.locked == true) return true
        if (matchStatus != MatchStatus.SCHEDULED) return true
        if (kickoffEpochMillis > 0L) {
            val cutoff = kickoffEpochMillis - (lockBeforeMinutes.coerceAtLeast(0L) * 60_000L)
            if (nowMillis >= cutoff) return true
        }
        return false
    }

    fun calculatePoints(
        prediction: PredictionDoc,
        officialHomeScore: Int,
        officialAwayScore: Int,
        officialFirstScorer: String,
        matchStatus: MatchStatus,
        settings: PredictionSettingsDoc
    ): ScoreBreakdown {
        // Void cancelled, abandoned, or postponed matches when configured
        if (matchStatus == MatchStatus.CANCELLED ||
            matchStatus == MatchStatus.ABANDONED ||
            (matchStatus == MatchStatus.POSTPONED && settings.voidOnPostponed)
        ) {
            return ScoreBreakdown(0L, false, false, false, false, false, 0L)
        }

        val officialOutcome = PredictionOutcome.fromScore(officialHomeScore, officialAwayScore)
        val predOutcome = prediction.outcomeEnum
        val predHome = prediction.predictedHomeScore.toInt()
        val predAway = prediction.predictedAwayScore.toInt()

        val exactHit = predHome == officialHomeScore && predAway == officialAwayScore
        val outcomeHit = predOutcome == officialOutcome || exactHit

        // Exact score replaces ordinary outcome points — never award both twice
        val resultPts = when {
            exactHit -> settings.exactScorePoints
            predOutcome == officialOutcome -> settings.correctOutcomePoints
            else -> 0L
        }

        val firstScorerHit = settings.allowFirstScorer &&
            prediction.firstScorerPrediction.isNotBlank() &&
            officialFirstScorer.isNotBlank() &&
            prediction.firstScorerPrediction.trim().equals(officialFirstScorer.trim(), ignoreCase = true)

        val officialBtts = officialHomeScore > 0 && officialAwayScore > 0
        val bttsHit = settings.allowBtts &&
            prediction.bttsPrediction != null &&
            prediction.bttsPrediction == officialBtts

        val officialGoalsCat = TotalGoalsCategory.fromTotal(officialHomeScore + officialAwayScore)
        val predGoalsCat = TotalGoalsCategory.fromRaw(prediction.totalGoalsCategory)
        val goalsHit = settings.allowTotalGoals && predGoalsCat != null && predGoalsCat == officialGoalsCat

        val total = resultPts +
            (if (firstScorerHit) settings.firstScorerPoints else 0L) +
            (if (bttsHit) settings.bttsPoints else 0L) +
            (if (goalsHit) settings.totalGoalsPoints else 0L)

        return ScoreBreakdown(
            totalPoints = total,
            outcomeHit = outcomeHit,
            exactScoreHit = exactHit,
            firstScorerHit = firstScorerHit,
            bttsHit = bttsHit,
            totalGoalsHit = goalsHit,
            resultComponentPoints = resultPts
        )
    }

    fun buildLeaderboard(
        predictions: List<PredictionDoc>,
        tournamentFilterId: String? = null,
        sinceEpochMillis: Long = 0L,
        onlyUserIds: Set<String>? = null
    ): List<PredictionLeaderboardEntry> {
        val eligible = predictions.filter { p ->
            (tournamentFilterId.isNullOrBlank() || p.tournamentId == tournamentFilterId) &&
                (onlyUserIds == null || p.userId in onlyUserIds) &&
                (sinceEpochMillis <= 0L || (p.submittedAt?.toDate()?.time ?: Long.MAX_VALUE) >= sinceEpochMillis) &&
                p.statusEnum != PredictionCalculationStatus.VOID
        }

        val byUser = eligible.groupBy { it.userId }
        val raw = byUser.map { (uid, list) ->
            val scored = list.filter { it.statusEnum == PredictionCalculationStatus.SCORED }
            val pts = scored.sumOf { it.pointsAwarded.toInt() }
            val correct = scored.count { it.outcomeHit || it.exactScoreHit }
            val exact = scored.count { it.exactScoreHit }
            val acc = if (scored.isNotEmpty()) ((correct * 100.0) / scored.size).toInt() else 0
            val latest = list.maxByOrNull { it.updatedAt?.seconds ?: it.submittedAt?.seconds ?: 0L }
            PredictionLeaderboardEntry(
                position = 0,
                userId = uid,
                username = latest?.username?.ifBlank { "Fan ${uid.take(4)}" } ?: "SG Fan",
                photoUrl = latest?.userPhotoUrl.orEmpty(),
                totalPoints = pts,
                totalPredictions = list.size,
                correctPredictions = correct,
                exactScores = exact,
                accuracyPercent = acc
            )
        }.sortedWith(
            compareByDescending<PredictionLeaderboardEntry> { it.totalPoints }
                .thenByDescending { it.exactScores }
                .thenByDescending { it.correctPredictions }
                .thenByDescending { it.accuracyPercent }
                .thenBy { it.username.lowercase() }
        )

        return raw.mapIndexed { idx, entry -> entry.copy(position = idx + 1) }
    }

    fun evaluateAchievements(userPredictions: List<PredictionDoc>, globalRank: Int?): List<PredictionAchievement> {
        // Never award achievements for cancelled or void matches
        val valid = userPredictions.filter { it.statusEnum != PredictionCalculationStatus.VOID }
        val scored = valid.filter { it.statusEnum == PredictionCalculationStatus.SCORED }
        val correctCount = scored.count { it.outcomeHit || it.exactScoreHit }
        val exactCount = scored.count { it.exactScoreHit }
        val totalPts = scored.sumOf { it.pointsAwarded }

        return listOf(
            PredictionAchievement(
                "first_pred",
                "First Prediction",
                "Submit your first match prediction",
                valid.isNotEmpty(),
                "#38BDF8"
            ),
            PredictionAchievement(
                "first_correct",
                "First Correct Call",
                "Correctly predict a confirmed match outcome",
                correctCount >= 1,
                "#00D26A"
            ),
            PredictionAchievement(
                "perfect_score",
                "Perfect Score",
                "Nail an exact full-time scoreline",
                exactCount >= 1,
                "#FFC928"
            ),
            PredictionAchievement(
                "ten_correct",
                "10 Correct Predictions",
                "Reach 10 accurate match predictions",
                correctCount >= 10,
                "#00A8FF"
            ),
            PredictionAchievement(
                "fifty_correct",
                "50 Correct Predictions",
                "Reach 50 accurate match predictions",
                correctCount >= 50,
                "#9B87F5"
            ),
            PredictionAchievement(
                "prediction_master",
                "Prediction Master",
                "Score 100+ total points from confirmed results",
                totalPts >= 100L,
                "#FFC928"
            ),
            PredictionAchievement(
                "weekly_champ",
                "Top Ranked",
                "Reach #1 on the SG Football leaderboard",
                globalRank == 1 && totalPts > 0L,
                "#FF6B4A"
            ),
            PredictionAchievement(
                "tournament_champ",
                "Tournament Specialist",
                "Hit 3+ exact scores in confirmed fixtures",
                exactCount >= 3,
                "#2DD4BF"
            )
        )
    }

    fun evaluateWeeklyChallenges(userPredictions: List<PredictionDoc>): List<WeeklyChallengeItem> {
        val weekAgo = System.currentTimeMillis() - (7L * 24L * 3600L * 1000L)
        val recent = userPredictions.filter {
            it.statusEnum != PredictionCalculationStatus.VOID &&
                (it.submittedAt?.toDate()?.time ?: System.currentTimeMillis()) >= weekAgo
        }
        val recentCorrect = recent.count { it.statusEnum == PredictionCalculationStatus.SCORED && (it.outcomeHit || it.exactScoreHit) }
        val recentExact = recent.count { it.statusEnum == PredictionCalculationStatus.SCORED && it.exactScoreHit }
        return listOf(
            WeeklyChallengeItem("wk_submit", "Matchday Predictor", "Submit 3 predictions this week", recent.size.coerceAtMost(3), 3, "Badge XP"),
            WeeklyChallengeItem("wk_correct", "Sharp Analyst", "Get 2 confirmed predictions right", recentCorrect.coerceAtMost(2), 2, "+Streak"),
            WeeklyChallengeItem("wk_exact", "Crystal Ball", "Hit 1 exact full-time scoreline", recentExact.coerceAtMost(1), 1, "Gold Flair")
        )
    }
}
