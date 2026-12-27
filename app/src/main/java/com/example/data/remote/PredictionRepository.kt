package com.example.data.remote

import com.example.data.model.MatchStatus
import com.example.data.model.PredictionCalculationLogDoc
import com.example.data.model.PredictionCalculationStatus
import com.example.data.model.PredictionDoc
import com.example.data.model.PredictionOutcome
import com.example.data.model.PredictionResultDoc
import com.example.data.model.PredictionSettingsDoc
import com.example.domain.PredictionEngine
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for non-gambling Match Predictions and Player Rating Overrides.
 * Enforces deterministic prediction IDs (userId__matchId) to prevent duplicates and blocks
 * submissions/edits after kickoff lock.
 */
class PredictionRepository(
    private val db: FirebaseFirestore
) {
    private val predictionsCol get() = db.collection("predictions")
    private val resultsCol get() = db.collection("predictionResults")
    private val settingsCol get() = db.collection("predictionSettings")
    private val logsCol get() = db.collection("predictionLogs")
    private val ratingOverridesCol get() = db.collection("playerRatingOverrides")

    fun observeAllPredictions(): Flow<List<PredictionDoc>> = callbackFlow {
        val reg = predictionsCol
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(400)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(PredictionDoc::class.java) }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeUserPredictions(userId: String): Flow<List<PredictionDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = predictionsCol
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(PredictionDoc::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: it.submittedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeSettings(): Flow<PredictionSettingsDoc> = callbackFlow {
        val reg = settingsCol.document("global")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(PredictionSettingsDoc())
                    return@addSnapshotListener
                }
                trySend(snap?.toObject(PredictionSettingsDoc::class.java) ?: PredictionSettingsDoc())
            }
        awaitClose { reg.remove() }
    }

    fun observeCalculationLogs(): Flow<List<PredictionCalculationLogDoc>> = callbackFlow {
        val reg = logsCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(PredictionCalculationLogDoc::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    fun observePlayerRatingOverrides(matchId: String): Flow<Map<String, Double>> = callbackFlow {
        if (matchId.isBlank()) {
            trySend(emptyMap())
            awaitClose { }
            return@callbackFlow
        }
        val reg = ratingOverridesCol
            .whereEqualTo("matchId", matchId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val map = mutableMapOf<String, Double>()
                snap?.documents?.forEach { d ->
                    val pid = d.getString("playerId").orEmpty()
                    val rating = d.getDouble("rating")
                    if (pid.isNotBlank() && rating != null) map[pid] = rating
                }
                trySend(map)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitPrediction(
        doc: PredictionDoc,
        matchStatus: MatchStatus,
        kickoffEpochMillis: Long,
        lockMinutesBeforeKickoff: Long = 0L
    ): Result<PredictionDoc> = try {
        require(doc.userId.isNotBlank()) { "Sign in to submit predictions." }
        require(doc.matchId.isNotBlank()) { "Invalid match selected." }
        if (PredictionEngine.isPredictionLocked(null, matchStatus, kickoffEpochMillis, lockBeforeMinutes = lockMinutesBeforeKickoff)) {
            return Result.failure(IllegalStateException("Predictions are locked for this match."))
        }
        val id = PredictionEngine.deterministicPredictionId(doc.userId, doc.matchId)
        val ref = predictionsCol.document(id)
        val outcome = PredictionOutcome.fromScore(doc.predictedHomeScore.toInt(), doc.predictedAwayScore.toInt())

        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (snap.exists()) {
                val alreadyLocked = snap.getBoolean("locked") == true
                if (alreadyLocked) throw IllegalStateException("This prediction is already locked after kickoff.")
                tx.update(
                    ref,
                    mapOf(
                        "outcome" to outcome.name,
                        "predictedHomeScore" to doc.predictedHomeScore.toInt().coerceIn(0, 30),
                        "predictedAwayScore" to doc.predictedAwayScore.toInt().coerceIn(0, 30),
                        "firstScorerPrediction" to doc.firstScorerPrediction.trim().take(60),
                        "bttsPrediction" to doc.bttsPrediction,
                        "totalGoalsCategory" to doc.totalGoalsCategory,
                        "username" to doc.username.take(60),
                        "userPhotoUrl" to doc.userPhotoUrl.take(300),
                        "friendGroupTag" to doc.friendGroupTag.trim().take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                tx.set(
                    ref,
                    mapOf(
                        "predictionId" to id,
                        "userId" to doc.userId,
                        "username" to doc.username.ifBlank { "SG Fan" }.take(60),
                        "userPhotoUrl" to doc.userPhotoUrl.take(300),
                        "matchId" to doc.matchId,
                        "tournamentId" to doc.tournamentId,
                        "competitionName" to doc.competitionName.take(80),
                        "homeTeamName" to doc.homeTeamName.take(80),
                        "awayTeamName" to doc.awayTeamName.take(80),
                        "kickoffLabel" to doc.kickoffLabel.take(40),
                        "kickoffEpochMillis" to kickoffEpochMillis,
                        "outcome" to outcome.name,
                        "predictedHomeScore" to doc.predictedHomeScore.toInt().coerceIn(0, 30),
                        "predictedAwayScore" to doc.predictedAwayScore.toInt().coerceIn(0, 30),
                        "firstScorerPrediction" to doc.firstScorerPrediction.trim().take(60),
                        "bttsPrediction" to doc.bttsPrediction,
                        "totalGoalsCategory" to doc.totalGoalsCategory,
                        "pointsAwarded" to 0,
                        "exactScoreHit" to false,
                        "outcomeHit" to false,
                        "calculationStatus" to PredictionCalculationStatus.PENDING.name,
                        "calculationVersion" to 0,
                        "locked" to false,
                        "friendGroupTag" to doc.friendGroupTag.trim().take(40),
                        "submittedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()

        Result.success(doc.copy(id = id, predictionId = id, outcome = outcome.name))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Scores (or safely recalculates) all predictions for a match using the official result.
     * Never alters a user's original prediction picks — only scoring/locking fields.
     */
    suspend fun scoreMatchPredictions(
        matchId: String,
        tournamentId: String,
        matchLabel: String,
        officialHomeScore: Int,
        officialAwayScore: Int,
        officialFirstScorer: String,
        matchStatus: MatchStatus,
        settings: PredictionSettingsDoc,
        actorUid: String,
        actorName: String,
        isRecalculation: Boolean
    ): Result<Int> = try {
        val snap = predictionsCol.whereEqualTo("matchId", matchId).get().await()
        val docs = snap.documents.mapNotNull { it.toObject(PredictionDoc::class.java) }
        val isVoid = matchStatus == MatchStatus.CANCELLED ||
            matchStatus == MatchStatus.ABANDONED ||
            (matchStatus == MatchStatus.POSTPONED && settings.voidOnPostponed)

        var totalPoints = 0L
        var maxVersion = 1L
        val batch = db.batch()
        docs.forEach { p ->
            val breakdown = PredictionEngine.calculatePoints(
                prediction = p,
                officialHomeScore = officialHomeScore,
                officialAwayScore = officialAwayScore,
                officialFirstScorer = officialFirstScorer,
                matchStatus = matchStatus,
                settings = settings
            )
            val newVersion = p.calculationVersion + 1L
            if (newVersion > maxVersion) maxVersion = newVersion
            totalPoints += breakdown.totalPoints

            val newStatus = if (isVoid) PredictionCalculationStatus.VOID.name else PredictionCalculationStatus.SCORED.name
            val predRef = predictionsCol.document(p.effectiveId)
            batch.update(
                predRef,
                mapOf(
                    "pointsAwarded" to breakdown.totalPoints.toInt(),
                    "outcomeHit" to breakdown.outcomeHit,
                    "exactScoreHit" to breakdown.exactScoreHit,
                    "calculationStatus" to newStatus,
                    "calculationVersion" to newVersion.toInt(),
                    "locked" to true,
                    "lockedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val resRef = resultsCol.document(p.effectiveId)
            batch.set(
                resRef,
                mapOf(
                    "predictionId" to p.effectiveId,
                    "userId" to p.userId,
                    "matchId" to p.matchId,
                    "tournamentId" to tournamentId,
                    "officialHomeScore" to officialHomeScore,
                    "officialAwayScore" to officialAwayScore,
                    "officialFirstScorer" to officialFirstScorer,
                    "points" to breakdown.totalPoints.toInt(),
                    "outcomePoints" to breakdown.resultComponentPoints.toInt(),
                    "exactScoreBonusApplied" to breakdown.exactScoreHit,
                    "firstScorerHit" to breakdown.firstScorerHit,
                    "bttsHit" to breakdown.bttsHit,
                    "totalGoalsHit" to breakdown.totalGoalsHit,
                    "calculationVersion" to newVersion.toInt(),
                    "calculatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        val logRef = logsCol.document()
        batch.set(
            logRef,
            mapOf(
                "matchId" to matchId,
                "matchLabel" to matchLabel.take(100),
                "tournamentId" to tournamentId,
                "officialScoreLabel" to if (isVoid) matchStatus.name else "$officialHomeScore - $officialAwayScore",
                "predictionsProcessed" to docs.size,
                "totalPointsAwarded" to totalPoints.toInt(),
                "isRecalculation" to isRecalculation,
                "calculationVersion" to maxVersion.toInt(),
                "performedBy" to actorUid,
                "performedByName" to actorName.ifBlank { "Admin" }.take(60),
                "note" to if (isVoid) "Voided (${matchStatus.name})" else if (isRecalculation) "Recalculated from corrected result" else "Official score calculation",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(docs.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveSettings(settings: PredictionSettingsDoc): Result<Unit> = try {
        settingsCol.document("global").set(
            mapOf(
                "predictionsEnabled" to settings.predictionsEnabled,
                "exactScorePoints" to settings.exactScorePoints.toInt().coerceIn(0, 50),
                "correctOutcomePoints" to settings.correctOutcomePoints.toInt().coerceIn(0, 50),
                "firstScorerPoints" to settings.firstScorerPoints.toInt().coerceIn(0, 50),
                "bttsPoints" to settings.bttsPoints.toInt().coerceIn(0, 50),
                "totalGoalsPoints" to settings.totalGoalsPoints.toInt().coerceIn(0, 50),
                "voidOnPostponed" to settings.voidOnPostponed,
                "eligibleCompetitionIds" to settings.eligibleCompetitionIds,
                "lockMinutesBeforeKickoff" to settings.lockMinutesBeforeKickoff.toInt().coerceIn(0, 180),
                "allowFirstScorer" to settings.allowFirstScorer,
                "allowBtts" to settings.allowBtts,
                "allowTotalGoals" to settings.allowTotalGoals,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun savePlayerRatingOverride(
        matchId: String,
        playerId: String,
        rating: Double,
        actorUid: String
    ): Result<Unit> = try {
        val cleanId = "${matchId}__${playerId}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
        ratingOverridesCol.document(cleanId).set(
            mapOf(
                "matchId" to matchId,
                "playerId" to playerId,
                "rating" to rating.coerceIn(1.0, 10.0),
                "updatedBy" to actorUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
