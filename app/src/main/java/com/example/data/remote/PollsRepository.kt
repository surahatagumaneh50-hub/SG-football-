package com.example.data.remote

import com.example.data.model.PollDoc
import com.example.data.model.PollOption
import com.example.data.model.PollStatus
import com.example.data.model.PollVoteDoc
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class PollsRepository(
    private val firestore: FirebaseFirestore
) {
    private val polls = firestore.collection("polls")
    private val votes = firestore.collection("pollVotes")

    fun observePublicPolls(): Flow<List<PollDoc>> = callbackFlow {
        val reg = polls
            .whereIn("status", listOf(PollStatus.PUBLISHED.name, PollStatus.CLOSED.name))
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(PollDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    fun observeAllPollsForAdmin(): Flow<List<PollDoc>> = callbackFlow {
        val reg = polls
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(PollDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    fun observeUserVotes(userId: String): Flow<Map<String, PollVoteDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyMap())
            awaitClose {}
            return@callbackFlow
        }
        val reg = votes.whereEqualTo("userId", userId).addSnapshotListener { snap, _ ->
            val map = mutableMapOf<String, PollVoteDoc>()
            snap?.documents.orEmpty().forEach { doc ->
                val v = doc.toObject(PollVoteDoc::class.java)?.copy(id = doc.id)
                if (v != null && v.pollId.isNotBlank()) map[v.pollId] = v
            }
            trySend(map)
        }
        awaitClose { reg.remove() }
    }

    suspend fun castVote(poll: PollDoc, userId: String, option: PollOption): Result<Unit> = runCatching {
        require(userId.isNotBlank()) { "Please sign in to vote." }
        require(poll.isOpenForVoting) { "This poll is closed for voting." }
        val voteId = "${poll.id}_$userId"
        val voteRef = votes.document(voteId)
        val pollRef = polls.document(poll.id)

        firestore.runTransaction { tx ->
            if (tx.get(voteRef).exists()) {
                throw IllegalStateException("You have already voted in this poll.")
            }
            val pollSnap = tx.get(pollRef)
            val status = pollSnap.getString("status").orEmpty()
            if (!status.equals(PollStatus.PUBLISHED.name, ignoreCase = true)) {
                throw IllegalStateException("Poll is not open for voting.")
            }
            val curTotal = pollSnap.getLong("totalVotes") ?: 0L
            @Suppress("UNCHECKED_CAST")
            val curMap = (pollSnap.get("optionVotes") as? Map<String, Long>)?.toMutableMap() ?: mutableMapOf()
            curMap[option.optionId] = (curMap[option.optionId] ?: 0L) + 1L

            tx.set(
                voteRef,
                hashMapOf(
                    "pollId" to poll.id,
                    "userId" to userId,
                    "optionId" to option.optionId,
                    "optionLabel" to option.label.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                pollRef,
                mapOf(
                    "totalVotes" to (curTotal + 1L),
                    "optionVotes" to curMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    suspend fun createOrUpdatePoll(poll: PollDoc, actorUid: String, actorName: String): Result<String> = runCatching {
        require(actorUid.isNotBlank())
        require(poll.question.trim().length >= 5) { "Question must be at least 5 characters." }
        require(poll.options.size >= 2) { "Provide at least 2 options." }
        val docRef = if (poll.id.isBlank()) polls.document() else polls.document(poll.id)
        val cleanOptions = poll.options.mapIndexed { idx, opt ->
            hashMapOf(
                "optionId" to opt.optionId.ifBlank { "opt_${idx + 1}" },
                "label" to opt.label.trim().take(120),
                "subtitle" to opt.subtitle.trim().take(120),
                "imageUrl" to opt.imageUrl.trim().take(600),
                "teamId" to opt.teamId.trim().take(128),
                "playerId" to opt.playerId.trim().take(128)
            )
        }
        val payload = hashMapOf<String, Any?>(
            "question" to poll.question.trim().take(240),
            "description" to poll.description.trim().take(500),
            "pollType" to poll.pollType.ifBlank { "MULTIPLE_CHOICE" },
            "status" to poll.status.ifBlank { PollStatus.PUBLISHED.name },
            "options" to cleanOptions,
            "isFeatured" to poll.isFeatured,
            "isDaily" to poll.isDaily,
            "countryId" to poll.countryId.trim().take(128),
            "countryName" to poll.countryName.trim().take(60),
            "competitionId" to poll.competitionId.trim().take(128),
            "competitionName" to poll.competitionName.trim().take(80),
            "relatedTeamId" to poll.relatedTeamId.trim().take(128),
            "relatedTeamName" to poll.relatedTeamName.trim().take(80),
            "relatedPlayerId" to poll.relatedPlayerId.trim().take(128),
            "relatedPlayerName" to poll.relatedPlayerName.trim().take(80),
            "closingAt" to poll.closingAt,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (poll.id.isBlank()) {
            payload["createdBy"] = actorUid
            payload["createdByName"] = actorName.take(80)
            payload["optionVotes"] = emptyMap<String, Long>()
            payload["totalVotes"] = 0L
            payload["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(payload).await()
        } else {
            docRef.update(payload).await()
        }
        docRef.id
    }

    suspend fun updatePollStatus(pollId: String, status: PollStatus): Result<Unit> = runCatching {
        polls.document(pollId).update(
            mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun deleteDraftPoll(pollId: String): Result<Unit> = runCatching {
        polls.document(pollId).delete().await()
    }
}
