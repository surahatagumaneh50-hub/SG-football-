package com.example.data.remote

import com.example.data.model.AchievementDefinitionDoc
import com.example.data.model.DefaultXpSystem
import com.example.data.model.UserAchievementDoc
import com.example.data.model.UserXpDoc
import com.example.data.model.XpConfigDoc
import com.example.data.model.XpTransactionDoc
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class XpRepository(
    private val firestore: FirebaseFirestore
) {
    private val configs = firestore.collection("xpConfigs")
    private val userXpCol = firestore.collection("userXP")
    private val txCol = firestore.collection("xpTransactions")
    private val badgeDefs = firestore.collection("achievementDefinitions")
    private val userBadges = firestore.collection("userAchievements")

    fun observeXpConfig(): Flow<XpConfigDoc> = callbackFlow {
        val reg = configs.document("global").addSnapshotListener { snap, _ ->
            trySend(snap?.toObject(XpConfigDoc::class.java) ?: XpConfigDoc())
        }
        awaitClose { reg.remove() }
    }

    fun observeUserXp(userId: String): Flow<UserXpDoc?> = callbackFlow {
        if (userId.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }
        val reg = userXpCol.document(userId).addSnapshotListener { snap, _ ->
            trySend(snap?.toObject(UserXpDoc::class.java)?.copy(id = snap.id, userId = snap.id))
        }
        awaitClose { reg.remove() }
    }

    fun observeXpLeaderboard(): Flow<List<UserXpDoc>> = callbackFlow {
        val reg = userXpCol.orderBy("totalXp", Query.Direction.DESCENDING).limit(100)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(UserXpDoc::class.java)?.copy(id = it.id, userId = it.id) })
            }
        awaitClose { reg.remove() }
    }

    fun observeTransactions(userId: String): Flow<List<XpTransactionDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = txCol.whereEqualTo("userId", userId).orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(XpTransactionDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    fun observeBadgeDefinitions(): Flow<List<AchievementDefinitionDoc>> = callbackFlow {
        val reg = badgeDefs.addSnapshotListener { snap, _ ->
            val docs = snap?.documents.orEmpty().mapNotNull { it.toObject(AchievementDefinitionDoc::class.java)?.copy(id = it.id) }
            trySend(if (docs.isEmpty()) DefaultXpSystem.defaultBadges else docs)
        }
        awaitClose { reg.remove() }
    }

    fun observeUserAchievements(userId: String): Flow<List<UserAchievementDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = userBadges.whereEqualTo("userId", userId).addSnapshotListener { snap, _ ->
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(UserAchievementDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    /**
     * Awards XP idempotently using deterministic txId = userId_eventType_entityId.
     * Prevents spam/duplicate farming for the same action.
     */
    suspend fun awardXpOnce(
        userId: String,
        displayName: String,
        countryCode: String,
        photoUrl: String,
        eventType: String,
        entityId: String,
        xpAmount: Long,
        description: String,
        config: XpConfigDoc = XpConfigDoc()
    ): Result<Boolean> = runCatching {
        if (userId.isBlank() || xpAmount <= 0L) return@runCatching false
        val safeEntity = entityId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48).ifBlank { "default" }
        val txId = "${userId}_${eventType}_$safeEntity".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
        val txRef = txCol.document(txId)
        val xpRef = userXpCol.document(userId)

        var awarded = false
        firestore.runTransaction { tx ->
            if (tx.get(txRef).exists()) return@runTransaction
            val xpSnap = tx.get(xpRef)
            val curTotal = xpSnap.getLong("totalXp") ?: 0L
            val curWeekly = xpSnap.getLong("weeklyXp") ?: 0L
            val curMonthly = xpSnap.getLong("monthlyXp") ?: 0L
            val curQuiz = xpSnap.getLong("quizXp") ?: 0L
            val curFantasy = xpSnap.getLong("fantasyXp") ?: 0L
            val curPolls = xpSnap.getLong("pollsVotedCount") ?: 0L
            val curQuizzes = xpSnap.getLong("quizzesCompletedCount") ?: 0L
            val curPreds = xpSnap.getLong("predictionsCount") ?: 0L
            val curExact = xpSnap.getLong("exactPredictionsCount") ?: 0L
            val curPosts = xpSnap.getLong("approvedPostsCount") ?: 0L

            val newTotal = curTotal + xpAmount.coerceIn(1L, 150L)
            val newLevel = DefaultXpSystem.resolveLevel(newTotal, config.levels)

            tx.set(
                txRef,
                hashMapOf(
                    "userId" to userId,
                    "eventType" to eventType,
                    "entityId" to safeEntity,
                    "xpAmount" to xpAmount.coerceIn(1L, 150L),
                    "description" to description.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                xpRef,
                hashMapOf(
                    "userId" to userId,
                    "displayName" to displayName.take(80),
                    "countryCode" to countryCode.take(8),
                    "photoUrl" to photoUrl.take(600),
                    "totalXp" to newTotal,
                    "weeklyXp" to (curWeekly + xpAmount),
                    "monthlyXp" to (curMonthly + xpAmount),
                    "quizXp" to if (eventType == "QUIZ_COMPLETE") curQuiz + xpAmount else curQuiz,
                    "fantasyXp" to if (eventType.startsWith("FANTASY_")) curFantasy + xpAmount else curFantasy,
                    "pollsVotedCount" to if (eventType == "POLL_VOTE") curPolls + 1L else curPolls,
                    "quizzesCompletedCount" to if (eventType == "QUIZ_COMPLETE") curQuizzes + 1L else curQuizzes,
                    "predictionsCount" to if (eventType == "PREDICTION_SUBMIT") curPreds + 1L else curPreds,
                    "exactPredictionsCount" to if (eventType == "PREDICTION_EXACT") curExact + 1L else curExact,
                    "approvedPostsCount" to if (eventType == "NEWS_PUBLISHED") curPosts + 1L else curPosts,
                    "level" to newLevel.level,
                    "levelTitle" to newLevel.title,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            awarded = true
        }.await()

        if (awarded) {
            runCatching { evaluateAutoBadges(userId, displayName, countryCode, photoUrl) }
        }
        awarded
    }

    private suspend fun evaluateAutoBadges(
        userId: String,
        displayName: String,
        countryCode: String,
        photoUrl: String
    ) {
        val snap = userXpCol.document(userId).get().await()
        val ux = snap.toObject(UserXpDoc::class.java) ?: return
        val toUnlock = mutableListOf<AchievementDefinitionDoc>()
        val defs = DefaultXpSystem.defaultBadges.associateBy { it.badgeId }

        if (ux.predictionsCount >= 1L) defs["first_prediction"]?.let(toUnlock::add)
        if (ux.exactPredictionsCount >= 1L) defs["perfect_prediction"]?.let(toUnlock::add)
        if (ux.pollsVotedCount >= 1L) defs["poll_participant"]?.let(toUnlock::add)
        if (ux.quizzesCompletedCount >= 1L) defs["quiz_master"]?.let(toUnlock::add)
        if (ux.fantasyXp >= 1L) defs["fantasy_manager"]?.let(toUnlock::add)
        if (ux.totalXp >= 500L) defs["football_historian"]?.let(toUnlock::add)
        if (ux.level >= 5L) defs["tournament_champion"]?.let(toUnlock::add)
        if (ux.approvedPostsCount >= 1L) defs["community_contributor"]?.let(toUnlock::add)
        if (ux.weeklyXp >= 150L) defs["weekly_champion"]?.let(toUnlock::add)

        toUnlock.forEach { badge ->
            val docId = "${userId}_${badge.badgeId}"
            val ref = userBadges.document(docId)
            if (!ref.get().await().exists()) {
                ref.set(
                    hashMapOf(
                        "userId" to userId,
                        "badgeId" to badge.badgeId,
                        "badgeName" to badge.name,
                        "iconKey" to badge.iconKey,
                        "colorHex" to badge.colorHex,
                        "xpReward" to badge.xpReward,
                        "earnedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun saveXpConfig(config: XpConfigDoc): Result<Unit> = runCatching {
        configs.document("global").set(
            hashMapOf(
                "onboardingCompleteXp" to config.onboardingCompleteXp.coerceIn(0L, 200L),
                "profileCompleteXp" to config.profileCompleteXp.coerceIn(0L, 200L),
                "predictionSubmitXp" to config.predictionSubmitXp.coerceIn(0L, 100L),
                "predictionOutcomeXp" to config.predictionOutcomeXp.coerceIn(0L, 150L),
                "predictionExactXp" to config.predictionExactXp.coerceIn(0L, 250L),
                "pollVoteXp" to config.pollVoteXp.coerceIn(0L, 100L),
                "quizCompleteXp" to config.quizCompleteXp.coerceIn(0L, 200L),
                "fantasyTeamSaveXp" to config.fantasyTeamSaveXp.coerceIn(0L, 150L),
                "fantasyGameweekXp" to config.fantasyGameweekXp.coerceIn(0L, 200L),
                "newsPublishedXp" to config.newsPublishedXp.coerceIn(0L, 200L),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun seedDefaultBadges(): Result<Unit> = runCatching {
        val batch = firestore.batch()
        DefaultXpSystem.defaultBadges.forEach { badge ->
            batch.set(
                badgeDefs.document(badge.badgeId),
                hashMapOf(
                    "badgeId" to badge.badgeId,
                    "name" to badge.name,
                    "iconKey" to badge.iconKey,
                    "description" to badge.description,
                    "unlockCondition" to badge.unlockCondition,
                    "xpReward" to badge.xpReward,
                    "colorHex" to badge.colorHex,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
        }
        batch.commit().await()
    }
}
