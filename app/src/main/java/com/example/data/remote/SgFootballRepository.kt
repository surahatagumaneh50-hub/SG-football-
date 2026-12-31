package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AuditLogDoc
import com.example.data.model.BroadcastNotificationDoc
import com.example.data.model.CompetitionDoc
import com.example.data.model.MatchStatus
import com.example.data.model.PlatformMediaDoc
import com.example.data.model.PlatformNewsDoc
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentMediaDoc
import com.example.data.model.TournamentNewsDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.example.data.model.UserNotificationDoc
import com.example.data.model.UserProfileDoc
import com.example.domain.TournamentEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SgFootballRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud data.")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        if (uid != userId) { emit(null); return@flow }
        val docPath = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.GET, docPath)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        photoUrl: String,
        authProvider: String = "GOOGLE",
        emailVerified: Boolean = false
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            val safeName = displayName.trim().ifBlank { "SG Manager" }.take(80)
            val safeEmail = auth.currentUser?.email?.trim()?.take(160) ?: ""
            val safePhoto = photoUrl.trim().take(500)
            val safeProvider = if (authProvider == "EMAIL_PASSWORD") "EMAIL_PASSWORD" else "GOOGLE"

            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "email" to safeEmail,
                    "displayName" to safeName,
                    "profilePhoto" to safePhoto,
                    "photoUrl" to safePhoto,
                    "authenticationProvider" to safeProvider,
                    "emailVerified" to emailVerified,
                    "accountType" to "NORMAL USER",
                    "accountStatus" to "ACTIVE",
                    "status" to "ACTIVE",
                    "language" to "en",
                    "themeMode" to "DARK",
                    "favoriteTeams" to emptyList<String>(),
                    "favoriteLeagues" to emptyList<String>(),
                    "favoritePlayers" to emptyList<String>(),
                    "reminderMatchIds" to emptyList<String>(),
                    "notifyGoals" to true,
                    "notifyKickoff" to true,
                    "notifyCards" to true,
                    "notifyNews" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                // Never create duplicate accounts or overwrite existing accountType/status/createdAt
                val existingFull = snap.getString("fullName").orEmpty()
                val existingDisplay = snap.getString("displayName").orEmpty()
                val existingPhoto = snap.getString("profilePhoto").orEmpty()
                val existingPhotoUrl = snap.getString("photoUrl").orEmpty()
                val updates = mutableMapOf<String, Any>(
                    "email" to safeEmail,
                    "authenticationProvider" to safeProvider,
                    "emailVerified" to emailVerified,
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingFull.isBlank() && safeName.isNotBlank()) updates["fullName"] = safeName
                if (existingDisplay.isBlank() && safeName.isNotBlank()) updates["displayName"] = safeName
                if (existingPhoto.isBlank() && safePhoto.isNotBlank()) updates["profilePhoto"] = safePhoto
                if (existingPhotoUrl.isBlank() && safePhoto.isNotBlank()) updates["photoUrl"] = safePhoto
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileFields(updates: Map<String, Any>): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeUpdates = updates.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---
    fun observeNotifications(userId: String): Flow<List<UserNotificationDoc>> = flow {
        val uid = requireUserId()
        if (uid != userId) { emit(emptyList()); return@flow }
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addNotification(title: String, body: String, category: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "SG Football Update" }.take(120),
                "body" to body.trim().ifBlank { "New activity recorded." }.take(500),
                "category" to if (category in listOf("GOAL", "KICKOFF", "CARD", "TOURNAMENT", "NEWS", "MEDIA")) category else "TOURNAMENT",
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notifId"
        return try {
            val uid = requireUserId()
            require(notifId.isNotBlank())
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(mapOf("readFlag" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBroadcastNotifications(): Flow<List<BroadcastNotificationDoc>> = flow {
        val uid = requireUserId()
        val path = "broadcastNotifications"
        emitAll(
            db.collection("broadcastNotifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BroadcastNotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(50)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Tournaments ---
    fun observeMyTournaments(userId: String): Flow<List<TournamentDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tournaments")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "tournaments")
        )
    }

    fun observePublicTournaments(): Flow<List<TournamentDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tournaments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "tournaments")
        )
    }

    fun observeTournament(tournamentId: String): Flow<TournamentDoc?> = flow {
        val uid = requireUserId()
        val path = "tournaments/$tournamentId"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .snapshots()
                .map { snap -> snap.toObject(TournamentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun createTournament(
        name: String,
        shortCode: String,
        description: String,
        country: String,
        location: String,
        season: String,
        startDate: String,
        endDate: String,
        registrationDeadline: String,
        format: String,
        status: String,
        visibility: String,
        registrationMode: String,
        maxTeams: Int,
        groupCount: Int,
        winPoints: Int,
        drawPoints: Int,
        lossPoints: Int,
        matchDurationMinutes: Int,
        doubleRoundRobin: Boolean,
        rulesText: String,
        sponsorName: String,
        organizationId: String = ""
    ): Result<String> {
        var docPath = "tournaments"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..100) { "Tournament name must be between 2 and 100 characters." }
            val ref = db.collection("tournaments").document()
            docPath = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "adminRoles" to mapOf(uid to "TOURNAMENT_OWNER"),
                "adminPermissions" to mapOf(uid to com.example.data.model.TournamentPermission.ALL_NAMES),
                "requirePlayerApproval" to false,
                "organizationId" to organizationId.trim().take(128),
                "createdBy" to uid,
                "name" to cleanName,
                "shortCode" to shortCode.trim().take(16).uppercase(),
                "description" to description.trim().take(1000),
                "country" to country.trim().take(60),
                "location" to location.trim().take(100),
                "season" to season.trim().ifBlank { "2026/27" }.take(24),
                "startDate" to startDate.trim().take(32),
                "endDate" to endDate.trim().take(32),
                "registrationDeadline" to registrationDeadline.trim().take(32),
                "format" to format,
                "status" to status,
                "visibility" to visibility,
                "registrationMode" to registrationMode,
                "maxTeams" to maxTeams.coerceIn(2, 64),
                "groupCount" to groupCount.coerceIn(1, 16),
                "winPoints" to winPoints.coerceIn(1, 5),
                "drawPoints" to drawPoints.coerceIn(0, 3),
                "lossPoints" to lossPoints.coerceIn(0, 2),
                "matchDurationMinutes" to matchDurationMinutes.coerceIn(20, 120),
                "doubleRoundRobin" to doubleRoundRobin,
                "rulesText" to rulesText.trim().take(2000),
                "sponsorName" to sponsorName.trim().take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            logAudit(ref.id, uid, listOf(uid), "TOURNAMENT_CREATED", "Created $cleanName ($format)")
            addNotification("Tournament Created", "$cleanName is now saved as $status.", "TOURNAMENT")
            // Best-effort global broadcast notification (rules restrict broadcast writes to platform admins)
            if (visibility == "PUBLIC") {
                runCatching {
                    db.collection("broadcastNotifications").document().set(
                        mapOf(
                            "title" to "New Tournament: $cleanName".take(120),
                            "body" to "${season.trim().ifBlank { "2026/27" }} · ${country.trim().ifBlank { "International" }} · $format ($status)".take(500),
                            "category" to "TOURNAMENT",
                            "audience" to "ALL_USERS",
                            "targetId" to ref.id,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTournament(tournamentId: String, ownerId: String, memberUids: List<String>, updates: Map<String, Any>): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            val uid = requireUserId()
            val safe = updates.toMutableMap().apply {
                remove("ownerId"); remove("createdAt"); remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("tournaments").document(tournamentId).update(safe).await()
            logAudit(tournamentId, ownerId, memberUids, "TOURNAMENT_UPDATED", "Updated fields: ${updates.keys.joinToString()}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Subcollections observation (aligned with allow list rules) ---
    private fun subCollectionQuery(tournament: TournamentDoc, subName: String, userId: String) =
        if (tournament.ownerId == userId || userId in tournament.memberUids) {
            db.collection("tournaments").document(tournament.id).collection(subName)
                .whereArrayContains("memberUids", userId)
        } else {
            db.collection("tournaments").document(tournament.id).collection(subName)
                .whereEqualTo("visibility", "PUBLIC")
        }

    fun observeTeams(tournament: TournamentDoc): Flow<List<TournamentTeamDoc>> = flow {
        val uid = requireUserId()
        val path = "tournaments/${tournament.id}/teams"
        emitAll(
            subCollectionQuery(tournament, "teams", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentTeamDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.groupName }, { it.seed }, { it.name }))
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePlayers(tournament: TournamentDoc): Flow<List<TournamentPlayerDoc>> = flow {
        val uid = requireUserId()
        val path = "tournaments/${tournament.id}/players"
        emitAll(
            subCollectionQuery(tournament, "players", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentPlayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.goals }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMatches(tournament: TournamentDoc): Flow<List<TournamentMatchDoc>> = flow {
        val uid = requireUserId()
        val path = "tournaments/${tournament.id}/matches"
        emitAll(
            subCollectionQuery(tournament, "matches", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentMatchDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.roundOrder }, { it.matchday }, { it.kickoffTime }))
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTournamentNews(tournament: TournamentDoc): Flow<List<TournamentNewsDoc>> = flow {
        val uid = requireUserId()
        val path = "tournaments/${tournament.id}/news"
        emitAll(
            subCollectionQuery(tournament, "news", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentNewsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTournamentMedia(tournament: TournamentDoc): Flow<List<TournamentMediaDoc>> = flow {
        val uid = requireUserId()
        val path = "tournaments/${tournament.id}/media"
        emitAll(
            subCollectionQuery(tournament, "media", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentMediaDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAuditLogs(tournament: TournamentDoc): Flow<List<AuditLogDoc>> = flow {
        val uid = requireUserId()
        if (tournament.ownerId != uid && uid !in tournament.memberUids) {
            emit(emptyList())
            return@flow
        }
        val path = "tournaments/${tournament.id}/auditLogs"
        emitAll(
            db.collection("tournaments").document(tournament.id).collection("auditLogs")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Mutations ---
    suspend fun addTeam(
        tournament: TournamentDoc,
        name: String,
        shortName: String,
        country: String,
        groupName: String,
        coachName: String,
        stadium: String,
        primaryColorHex: String,
        seed: Int
    ): Result<String> {
        val path = "tournaments/${tournament.id}/teams"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanShort = shortName.trim().uppercase().take(8)
            val cleanCountry = country.trim().take(60)
            val cleanColor = primaryColorHex.take(12).ifBlank { "#00A8FF" }
            require(cleanName.length in 2..80) { "Team name must be 2–80 characters." }
            require(cleanShort.length in 2..8) { "Short code must be 2–8 characters." }

            // Reuse existing global team with matching name to avoid duplicates
            val existingSnap = runCatching { db.collection("teams").get().await() }.getOrNull()
            val matchedGlobalId = existingSnap?.documents?.firstOrNull { doc ->
                val docName = doc.getString("name").orEmpty()
                docName.equals(cleanName, ignoreCase = true)
            }?.id

            val ref = db.collection("tournaments").document(tournament.id).collection("teams").document()
            val batch = db.batch()
            val globalTeamId = if (!matchedGlobalId.isNullOrBlank()) {
                matchedGlobalId
            } else {
                val gRef = db.collection("teams").document()
                batch.set(
                    gRef,
                    mapOf(
                        "ownerId" to uid,
                        "managerUid" to uid,
                        "managerUids" to listOf(uid),
                        "managerName" to (auth.currentUser?.displayName ?: auth.currentUser?.email ?: "Manager").take(80),
                        "name" to cleanName,
                        "shortName" to cleanShort,
                        "country" to cleanCountry,
                        "teamType" to "CLUB",
                        "category" to "SENIOR",
                        "status" to "ACTIVE",
                        "verified" to false,
                        "stadium" to stadium.trim().take(100),
                        "primaryColorHex" to cleanColor,
                        "secondaryColorHex" to "#FFFFFF",
                        "followerUids" to emptyList<String>(),
                        "followerCount" to 0,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                gRef.id
            }
            val payload = mapOf(
                "ownerId" to tournament.ownerId,
                "memberUids" to tournament.memberUids,
                "visibility" to tournament.visibility,
                "tournamentId" to tournament.id,
                "globalTeamId" to globalTeamId,
                "name" to cleanName,
                "shortName" to cleanShort,
                "country" to cleanCountry,
                "groupName" to groupName.trim().take(16),
                "coachName" to coachName.trim().take(80),
                "stadium" to stadium.trim().take(100),
                "primaryColorHex" to cleanColor,
                "secondaryColorHex" to "#FFFFFF",
                "seed" to seed.coerceIn(0, 128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(ref, payload)
            batch.commit().await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "TEAM_ADDED", "Added team $cleanName ($cleanShort) linked to global $globalTeamId")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeam(tournament: TournamentDoc, teamId: String, teamName: String): Result<Unit> {
        val path = "tournaments/${tournament.id}/teams/$teamId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).collection("teams").document(teamId).delete().await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "TEAM_REMOVED", "Removed team $teamName")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addPlayer(
        tournament: TournamentDoc,
        team: TournamentTeamDoc,
        fullName: String,
        nationality: String,
        position: String,
        shirtNumber: Int,
        age: Int,
        bio: String
    ): Result<String> {
        val path = "tournaments/${tournament.id}/players"
        return try {
            requireUserId()
            val cleanName = fullName.trim()
            require(cleanName.length in 2..80) { "Player name must be 2–80 characters." }
            val ref = db.collection("tournaments").document(tournament.id).collection("players").document()
            val payload = mapOf(
                "ownerId" to tournament.ownerId,
                "memberUids" to tournament.memberUids,
                "visibility" to tournament.visibility,
                "teamId" to team.id,
                "teamName" to team.name,
                "fullName" to cleanName,
                "nationality" to nationality.trim().take(60),
                "position" to if (position in listOf("GK", "DEF", "MID", "FWD")) position else "MID",
                "shirtNumber" to shirtNumber.coerceIn(1, 99),
                "age" to age.coerceIn(10, 65),
                "bio" to bio.trim().take(600),
                "appearances" to 0,
                "goals" to 0,
                "assists" to 0,
                "yellowCards" to 0,
                "redCards" to 0,
                "cleanSheets" to 0,
                "saves" to 0,
                "rating" to 7.0,
                "verified" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "PLAYER_ADDED", "Registered $cleanName to ${team.name}")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerStats(
        tournament: TournamentDoc,
        playerId: String,
        playerName: String,
        goals: Int,
        assists: Int,
        appearances: Int,
        yellowCards: Int,
        redCards: Int,
        cleanSheets: Int,
        saves: Int,
        rating: Double
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/players/$playerId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).collection("players").document(playerId)
                .update(
                    mapOf(
                        "goals" to goals.coerceIn(0, 1000),
                        "assists" to assists.coerceIn(0, 1000),
                        "appearances" to appearances.coerceIn(0, 1000),
                        "yellowCards" to yellowCards.coerceIn(0, 200),
                        "redCards" to redCards.coerceIn(0, 100),
                        "cleanSheets" to cleanSheets.coerceIn(0, 500),
                        "saves" to saves.coerceIn(0, 5000),
                        "rating" to rating.coerceIn(0.0, 10.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "STATS_UPDATED", "Verified stats for $playerName ($goals G / $assists A)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun generateAndSaveFixtures(
        tournament: TournamentDoc,
        teams: List<TournamentTeamDoc>,
        existingMatches: List<TournamentMatchDoc>
    ): Result<Int> {
        val path = "tournaments/${tournament.id}/matches"
        return try {
            requireUserId()
            val activeTeamsOnly = teams.filter { it.registrationStatus != "REMOVED" }
            val generated = TournamentEngine.generateFixtures(tournament, activeTeamsOnly)
            if (generated.isEmpty()) {
                return Result.failure(IllegalArgumentException("Add at least 2 active teams to generate fixtures."))
            }
            // Preserve finished or live results — only add fixtures that don't already have an identical pairing & matchday
            val existingKeys = existingMatches.map { "${it.homeTeamId}_${it.awayTeamId}_${it.matchday}_${it.groupName}" }.toSet()
            val toCreate = generated.filterNot { "${it.homeTeamId}_${it.awayTeamId}_${it.matchday}_${it.groupName}" in existingKeys }
            if (toCreate.isEmpty()) return Result.success(0)

            val batch = db.batch()
            val colRef = db.collection("tournaments").document(tournament.id).collection("matches")
            toCreate.forEach { f ->
                val ref = colRef.document()
                batch.set(
                    ref,
                    mapOf(
                        "ownerId" to tournament.ownerId,
                        "memberUids" to tournament.memberUids,
                        "visibility" to tournament.visibility,
                        "homeTeamId" to f.homeTeamId,
                        "homeTeamName" to f.homeTeamName,
                        "homeShort" to f.homeShort,
                        "homeColorHex" to f.homeColorHex,
                        "awayTeamId" to f.awayTeamId,
                        "awayTeamName" to f.awayTeamName,
                        "awayShort" to f.awayShort,
                        "awayColorHex" to f.awayColorHex,
                        "homeScore" to 0,
                        "awayScore" to 0,
                        "roundName" to f.roundName,
                        "roundOrder" to f.roundOrder.toInt(),
                        "matchday" to f.matchday.toInt(),
                        "groupName" to f.groupName,
                        "bracketSlot" to f.bracketSlot.toInt(),
                        "nextMatchId" to "",
                        "kickoffDate" to f.kickoffDate,
                        "kickoffTime" to f.kickoffTime,
                        "venue" to f.venue,
                        "referee" to "TBD",
                        "status" to MatchStatus.SCHEDULED.name,
                        "minute" to 0,
                        "tournamentId" to tournament.id,
                        "homeGlobalTeamId" to f.homeGlobalTeamId,
                        "awayGlobalTeamId" to f.awayGlobalTeamId,
                        "notes" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "FIXTURES_GENERATED", "Generated ${toCreate.size} fixtures (${tournament.format}). Existing results preserved.")
            Result.success(toCreate.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun generateNextSwissRound(
        tournament: TournamentDoc,
        teams: List<TournamentTeamDoc>,
        existingMatches: List<TournamentMatchDoc>
    ): Result<Int> {
        val path = "tournaments/${tournament.id}/matches"
        return try {
            requireUserId()
            val activeTeamsOnly = teams.filter { it.registrationStatus != "REMOVED" }
            val nextRound = (existingMatches.maxOfOrNull { it.roundOrder.toInt() } ?: 0) + 1
            val generated = TournamentEngine.generateSwissNextRound(
                teams = activeTeamsOnly,
                existingMatches = existingMatches,
                roundNumber = nextRound,
                baseDate = tournament.startDate.ifBlank { "Matchday $nextRound" }
            )
            if (generated.isEmpty()) {
                return Result.failure(IllegalArgumentException("Need at least 2 active teams to generate the next Swiss round."))
            }
            val batch = db.batch()
            val colRef = db.collection("tournaments").document(tournament.id).collection("matches")
            generated.forEach { f ->
                val ref = colRef.document()
                batch.set(
                    ref,
                    mapOf(
                        "ownerId" to tournament.ownerId,
                        "memberUids" to tournament.memberUids,
                        "visibility" to tournament.visibility,
                        "homeTeamId" to f.homeTeamId,
                        "homeTeamName" to f.homeTeamName,
                        "homeShort" to f.homeShort,
                        "homeColorHex" to f.homeColorHex,
                        "awayTeamId" to f.awayTeamId,
                        "awayTeamName" to f.awayTeamName,
                        "awayShort" to f.awayShort,
                        "awayColorHex" to f.awayColorHex,
                        "homeScore" to 0,
                        "awayScore" to 0,
                        "roundName" to f.roundName,
                        "roundOrder" to f.roundOrder.toInt(),
                        "matchday" to f.matchday.toInt(),
                        "groupName" to f.groupName,
                        "bracketSlot" to f.bracketSlot.toInt(),
                        "nextMatchId" to "",
                        "kickoffDate" to f.kickoffDate,
                        "kickoffTime" to f.kickoffTime,
                        "venue" to f.venue,
                        "referee" to "TBD",
                        "status" to MatchStatus.SCHEDULED.name,
                        "minute" to 0,
                        "tournamentId" to tournament.id,
                        "homeGlobalTeamId" to f.homeGlobalTeamId,
                        "awayGlobalTeamId" to f.awayGlobalTeamId,
                        "notes" to "Swiss Round $nextRound",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "SWISS_ROUND_GENERATED", "Generated Swiss Round $nextRound (${generated.size} matches).")
            Result.success(generated.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createManualMatch(
        tournament: TournamentDoc,
        home: TournamentTeamDoc,
        away: TournamentTeamDoc,
        roundName: String,
        matchday: Int,
        kickoffDate: String,
        kickoffTime: String,
        venue: String,
        referee: String
    ): Result<String> {
        val path = "tournaments/${tournament.id}/matches"
        return try {
            requireUserId()
            require(home.id != away.id) { "Home and away teams must be different." }
            val ref = db.collection("tournaments").document(tournament.id).collection("matches").document()
            ref.set(
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "homeTeamId" to home.id,
                    "homeTeamName" to home.name,
                    "homeShort" to home.shortName,
                    "homeColorHex" to home.primaryColorHex,
                    "awayTeamId" to away.id,
                    "awayTeamName" to away.name,
                    "awayShort" to away.shortName,
                    "awayColorHex" to away.primaryColorHex,
                    "homeScore" to 0,
                    "awayScore" to 0,
                    "roundName" to roundName.trim().ifBlank { "Matchday $matchday" }.take(60),
                    "roundOrder" to matchday.coerceIn(0, 100),
                    "matchday" to matchday.coerceIn(0, 100),
                    "groupName" to home.groupName,
                    "bracketSlot" to 0,
                    "nextMatchId" to "",
                    "kickoffDate" to kickoffDate.trim().take(32),
                    "kickoffTime" to kickoffTime.trim().ifBlank { "19:00" }.take(16),
                    "venue" to venue.trim().ifBlank { home.stadium.ifBlank { "Main Stadium" } }.take(100),
                    "referee" to referee.trim().ifBlank { "TBD" }.take(80),
                    "status" to MatchStatus.SCHEDULED.name,
                    "minute" to 0,
                    "tournamentId" to tournament.id,
                    "homeGlobalTeamId" to home.globalTeamId,
                    "awayGlobalTeamId" to away.globalTeamId,
                    "notes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "MATCH_CREATED", "${home.shortName} vs ${away.shortName} ($roundName)")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchResult(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        homeScore: Int,
        awayScore: Int,
        status: String,
        minute: Int,
        notes: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
                .update(
                    mapOf(
                        "homeScore" to homeScore.coerceIn(0, 50),
                        "awayScore" to awayScore.coerceIn(0, 50),
                        "status" to status,
                        "minute" to minute.coerceIn(0, 150),
                        "notes" to notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logAudit(
                tournament.id, tournament.ownerId, tournament.memberUids,
                "MATCH_RESULT_SAVED",
                "${match.homeShort} $homeScore-$awayScore ${match.awayShort} [$status]"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    data class MatchDetailsUpdate(
        val homeTeam: TournamentTeamDoc?,
        val awayTeam: TournamentTeamDoc?,
        val roundName: String,
        val matchday: Int,
        val groupName: String,
        val kickoffDate: String,
        val kickoffTime: String,
        val venue: String,
        val referee: String,
        val status: String
    )

    suspend fun updateMatchDetails(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        update: MatchDetailsUpdate
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}"
        return try {
            requireUserId()
            val allowedStatuses = setOf(
                MatchStatus.SCHEDULED.name,
                MatchStatus.POSTPONED.name,
                MatchStatus.CANCELLED.name
            )
            val safeStatus = update.status.uppercase().takeIf { it in allowedStatuses } ?: match.status
            val isPreMatch = match.status in allowedStatuses

            val updates = mutableMapOf<String, Any>(
                "roundName" to update.roundName.trim().ifBlank { "Matchday ${update.matchday.coerceAtLeast(1)}" }.take(60),
                "roundOrder" to update.matchday.coerceIn(0, 100),
                "matchday" to update.matchday.coerceIn(0, 100),
                "groupName" to update.groupName.trim().take(40),
                "kickoffDate" to update.kickoffDate.trim().take(32),
                "kickoffTime" to update.kickoffTime.trim().ifBlank { "19:00" }.take(16),
                "venue" to update.venue.trim().ifBlank { "Main Stadium" }.take(100),
                "referee" to update.referee.trim().ifBlank { "TBD" }.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isPreMatch && update.homeTeam != null && update.awayTeam != null) {
                require(update.homeTeam.id != update.awayTeam.id) { "Home and away teams must be different." }
                updates["homeTeamId"] = update.homeTeam.id
                updates["homeTeamName"] = update.homeTeam.name
                updates["homeShort"] = update.homeTeam.shortName
                updates["homeColorHex"] = update.homeTeam.primaryColorHex
                updates["homeGlobalTeamId"] = update.homeTeam.globalTeamId
                updates["awayTeamId"] = update.awayTeam.id
                updates["awayTeamName"] = update.awayTeam.name
                updates["awayShort"] = update.awayTeam.shortName
                updates["awayColorHex"] = update.awayTeam.primaryColorHex
                updates["awayGlobalTeamId"] = update.awayTeam.globalTeamId
            }

            if (isPreMatch) {
                updates["status"] = safeStatus
                updates["matchStatus"] = safeStatus
                updates["matchPhase"] = when (safeStatus) {
                    MatchStatus.POSTPONED.name -> "POSTPONED"
                    MatchStatus.CANCELLED.name -> "CANCELLED"
                    else -> "NOT_STARTED"
                }
            }

            db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
                .update(updates)
                .await()

            val hLabel = if (isPreMatch && update.homeTeam != null) update.homeTeam.shortName else match.homeShort
            val aLabel = if (isPreMatch && update.awayTeam != null) update.awayTeam.shortName else match.awayShort
            val action = if (safeStatus != match.status) "MATCH_STATUS_CHANGED" else "MATCH_UPDATED"
            logAudit(
                tournament.id, tournament.ownerId, tournament.memberUids,
                action,
                "$hLabel vs $aLabel (${updates["roundName"]} · ${updates["kickoffDate"]} ${updates["kickoffTime"]}) [$safeStatus]"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(
        tournament: TournamentDoc,
        match: TournamentMatchDoc
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
                .delete()
                .await()
            logAudit(
                tournament.id, tournament.ownerId, tournament.memberUids,
                "MATCH_DELETED",
                "Deleted ${match.homeShort} vs ${match.awayShort} (${match.roundName})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTournamentNews(
        tournament: TournamentDoc,
        title: String,
        summary: String,
        content: String,
        category: String,
        authorName: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/news"
        return try {
            requireUserId()
            val ref = db.collection("tournaments").document(tournament.id).collection("news").document()
            ref.set(
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "title" to title.trim().take(140),
                    "summary" to summary.trim().take(300),
                    "content" to content.trim().take(4000),
                    "category" to category.trim().ifBlank { "Tournament News" }.take(40),
                    "authorName" to authorName.trim().ifBlank { "Tournament Admin" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "NEWS_PUBLISHED", "Published: ${title.take(60)}")
            // Best-effort follower broadcast for tournament news
            val uid = auth.currentUser?.uid
            if (uid != null && tournament.visibility == "PUBLIC") {
                runCatching {
                    db.collection("broadcastNotifications").document().set(
                        mapOf(
                            "title" to title.trim().ifBlank { "${tournament.name} Update" }.take(120),
                            "body" to summary.trim().ifBlank { content.trim().ifBlank { "New tournament update published." } }.take(500),
                            "category" to "NEWS",
                            "audience" to "TOURNAMENT_FOLLOWERS",
                            "targetId" to tournament.id,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTournamentMedia(
        tournament: TournamentDoc,
        title: String,
        description: String,
        mediaType: String,
        category: String,
        mediaUrl: String,
        albumName: String,
        uploaderName: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/media"
        return try {
            requireUserId()
            val cleanUrl = mediaUrl.trim()
            require(cleanUrl.startsWith("https://")) { "Media URL must start with https://" }
            val ref = db.collection("tournaments").document(tournament.id).collection("media").document()
            ref.set(
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(500),
                    "mediaType" to if (mediaType == "VIDEO") "VIDEO" else "PHOTO",
                    "category" to category.trim().ifBlank { "Match Highlights" }.take(40),
                    "mediaUrl" to cleanUrl.take(600),
                    "albumName" to albumName.trim().ifBlank { "General" }.take(60),
                    "uploaderName" to uploaderName.trim().ifBlank { "Media Manager" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(tournament.id, tournament.ownerId, tournament.memberUids, "MEDIA_ADDED", "Added $mediaType: ${title.take(60)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Original Platform Content Feeds (Firestore) ---
    fun observePublishedCompetitions(): Flow<List<CompetitionDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("competitions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompetitionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "ARCHIVED" }
                        .sortedByDescending { it.featuredFlag }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "competitions")
        )
    }

    fun observePublishedNews(): Flow<List<PlatformNewsDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("platformNews")
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlatformNewsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "platformNews")
        )
    }

    fun observeApprovedMedia(): Flow<List<PlatformMediaDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("platformMedia")
                .whereEqualTo("status", "APPROVED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlatformMediaDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "platformMedia")
        )
    }

    private suspend fun logAudit(
        tournamentId: String,
        ownerId: String,
        memberUids: List<String>,
        action: String,
        details: String
    ) {
        try {
            val user = auth.currentUser ?: return
            val ref = db.collection("tournaments").document(tournamentId).collection("auditLogs").document()
            ref.set(
                mapOf(
                    "ownerId" to ownerId,
                    "memberUids" to memberUids,
                    "actorUid" to user.uid,
                    "actorName" to (user.displayName?.take(80)?.ifBlank { "Manager" } ?: "Manager"),
                    "action" to action.take(80),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Audit log write failure should never crash main transaction flow
        }
    }
}
