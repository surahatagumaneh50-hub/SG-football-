package com.example.data.remote

import android.net.Uri
import com.example.data.model.PublicProfileDoc
import com.example.data.model.UserBlockDoc
import com.example.data.model.UserFollowDoc
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CommunityProfileRepository(
    private val firestore: FirebaseFirestore
) {
    private val profiles = firestore.collection("publicProfiles")
    private val follows = firestore.collection("userFollows")
    private val blocks = firestore.collection("userBlocks")
    private val reports = firestore.collection("contentReports")

    fun observePublicProfile(userId: String): Flow<PublicProfileDoc?> = callbackFlow {
        if (userId.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }
        val reg = profiles.document(userId).addSnapshotListener { snap, _ ->
            trySend(snap?.toObject(PublicProfileDoc::class.java)?.copy(id = snap.id, userId = snap.id))
        }
        awaitClose { reg.remove() }
    }

    fun observePublicProfilesDirectory(): Flow<List<PublicProfileDoc>> = callbackFlow {
        val reg = profiles.limit(100).addSnapshotListener { snap, _ ->
            val list = snap?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(PublicProfileDoc::class.java)?.copy(id = doc.id, userId = doc.id)
            }.filter { it.isPublicProfile }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeFollowing(userId: String): Flow<List<UserFollowDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = follows.whereEqualTo("followerUserId", userId).addSnapshotListener { snap, _ ->
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(UserFollowDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    fun observeFollowers(userId: String): Flow<List<UserFollowDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = follows.whereEqualTo("targetUserId", userId).addSnapshotListener { snap, _ ->
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(UserFollowDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    fun observeBlocked(userId: String): Flow<List<UserBlockDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = blocks.whereEqualTo("blockerUserId", userId).addSnapshotListener { snap, _ ->
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(UserBlockDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    suspend fun saveIdentityProfile(profile: PublicProfileDoc): Result<Unit> = runCatching {
        val uid = profile.effectiveUserId
        require(uid.isNotBlank()) { "User ID is required" }
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "username" to profile.username.trim().take(40),
            "displayName" to profile.displayName.trim().take(80),
            "fullName" to profile.fullName.trim().take(80),
            "photoUrl" to profile.photoUrl.trim().take(600),
            "countryId" to profile.countryId.trim().take(128),
            "countryCode" to profile.countryCode.trim().take(8),
            "countryName" to profile.countryName.trim().take(60),
            "bio" to profile.bio.trim().take(400),
            "mainTeamId" to profile.mainTeamId.trim().take(128),
            "mainTeamName" to profile.mainTeamName.trim().take(80),
            "mainPlayerId" to profile.mainPlayerId.trim().take(128),
            "mainPlayerName" to profile.mainPlayerName.trim().take(80),
            "profileBgId" to profile.profileBgId.ifBlank { "stadium_night" }.take(40),
            "favoriteTeamIds" to profile.favoriteTeamIds.distinct().take(50),
            "favoritePlayerIds" to profile.favoritePlayerIds.distinct().take(80),
            "displayedBadgeIds" to profile.displayedBadgeIds.distinct().take(20),
            "isPublicProfile" to profile.isPublicProfile,
            "showBio" to profile.showBio,
            "showFavorites" to profile.showFavorites,
            "showPredictions" to profile.showPredictions,
            "showFantasy" to profile.showFantasy,
            "showAchievements" to profile.showAchievements,
            "level" to profile.level.coerceIn(1L, 20L),
            "xp" to profile.xp.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        profiles.document(uid).set(payload, SetOptions.merge()).await()
    }

    suspend fun uploadProfilePhoto(userId: String, uri: Uri): Result<String> = runCatching {
        val ref = FirebaseStorage.getInstance().reference
            .child("profile_photos/$userId/avatar_${System.currentTimeMillis()}.jpg")
        ref.putFile(uri).await()
        ref.downloadUrl.await().toString()
    }

    suspend fun followUser(
        followerUid: String,
        followerName: String,
        followerPhoto: String,
        targetUid: String,
        targetName: String,
        targetPhoto: String
    ): Result<Unit> = runCatching {
        require(followerUid.isNotBlank() && targetUid.isNotBlank() && followerUid != targetUid)
        val docId = "${followerUid}_${targetUid}"
        val payload = hashMapOf(
            "followerUserId" to followerUid,
            "followerDisplayName" to followerName.take(80),
            "followerPhotoUrl" to followerPhoto.take(600),
            "targetUserId" to targetUid,
            "targetDisplayName" to targetName.take(80),
            "targetPhotoUrl" to targetPhoto.take(600),
            "createdAt" to Timestamp.now()
        )
        follows.document(docId).set(payload).await()
        // Best-effort counter update on own profile
        profiles.document(followerUid).set(
            mapOf("userId" to followerUid, "followingCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge()
        ).await()
    }

    suspend fun unfollowUser(followerUid: String, targetUid: String): Result<Unit> = runCatching {
        val docId = "${followerUid}_${targetUid}"
        follows.document(docId).delete().await()
    }

    suspend fun blockUser(blockerUid: String, blockedUid: String, blockedName: String): Result<Unit> = runCatching {
        require(blockerUid.isNotBlank() && blockedUid.isNotBlank() && blockerUid != blockedUid)
        val docId = "${blockerUid}_${blockedUid}"
        blocks.document(docId).set(
            mapOf(
                "blockerUserId" to blockerUid,
                "blockedUserId" to blockedUid,
                "blockedDisplayName" to blockedName.take(80),
                "createdAt" to Timestamp.now()
            )
        ).await()
        // Remove any existing follow relationship
        runCatching { follows.document("${blockerUid}_${blockedUid}").delete().await() }
    }

    suspend fun unblockUser(blockerUid: String, blockedUid: String): Result<Unit> = runCatching {
        blocks.document("${blockerUid}_${blockedUid}").delete().await()
    }

    suspend fun reportTarget(
        reporterUid: String,
        targetType: String,
        targetId: String,
        reason: String
    ): Result<Unit> = runCatching {
        require(reporterUid.isNotBlank()) { "Please sign in to report content." }
        val cleanReason = reason.trim().take(500)
        require(cleanReason.length >= 3) { "Please provide a brief reason." }
        reports.add(
            mapOf(
                "reporterUid" to reporterUid,
                "targetType" to targetType.uppercase(),
                "targetId" to targetId.take(128),
                "reason" to cleanReason,
                "status" to "OPEN",
                "createdAt" to Timestamp.now(),
                "updatedAt" to Timestamp.now()
            )
        ).await()
    }
}
