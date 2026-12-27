package com.example.data.remote

import android.net.Uri
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.PlayerStatisticsDoc
import com.example.data.model.PlayerTransferDoc
import com.example.data.model.ProfileHelpers
import com.example.data.model.ProfileMediaDoc
import com.example.data.model.TeamPlayerLinkDoc
import com.example.data.model.TeamStatisticsDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Backend repository powering Team Details, Edit Team, Player Details, Edit Player,
 * squad links (`teamPlayers`), immutable transfers (`playerTransfers`),
 * scoped statistics (`playerStatistics` / `teamStatistics`), media galleries (`teamMedia` / `playerMedia`),
 * Firebase Storage image uploads, and immutable audit logs (`profileAuditLogs`).
 */
class ProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = Firebase.storage
) {
    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to manage team or player profiles.")

    private fun actorName(): String =
        auth.currentUser?.displayName?.take(80)?.ifBlank { "Manager" } ?: "Manager"

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.safeCatch(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            val toLog = fs ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-time Observation ---
    fun observeTeam(teamId: String): Flow<GlobalTeamDoc?> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("teams").document(teamId)
                .snapshots()
                .map { it.toObject(GlobalTeamDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .safeCatch(uid, OperationType.GET, "teams/$teamId")
        )
    }

    fun observePlayer(playerId: String): Flow<GlobalPlayerDoc?> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("players").document(playerId)
                .snapshots()
                .map { it.toObject(GlobalPlayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .safeCatch(uid, OperationType.GET, "players/$playerId")
        )
    }

    fun observeTeamSquadLinks(teamId: String): Flow<List<TeamPlayerLinkDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("teamPlayers")
                .whereEqualTo("teamId", teamId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamPlayerLinkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<TeamPlayerLinkDoc> { it.active }
                            .thenByDescending { it.isCaptain }
                            .thenByDescending { it.isViceCaptain }
                            .thenBy { it.shirtNumber })
                }
                .safeCatch(uid, OperationType.LIST, "teamPlayers")
        )
    }

    fun observePlayerTeamHistory(playerId: String): Flow<List<TeamPlayerLinkDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("teamPlayers")
                .whereEqualTo("playerId", playerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamPlayerLinkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<TeamPlayerLinkDoc> { it.active }
                            .thenByDescending { it.joinedDate })
                }
                .safeCatch(uid, OperationType.LIST, "teamPlayers")
        )
    }

    fun observePlayerTransfers(playerId: String): Flow<List<PlayerTransferDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("playerTransfers")
                .whereEqualTo("playerId", playerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerTransferDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch(uid, OperationType.LIST, "playerTransfers")
        )
    }

    fun observePlayerStatistics(playerId: String): Flow<List<PlayerStatisticsDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("playerStatistics")
                .whereEqualTo("playerId", playerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerStatisticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.season }
                }
                .safeCatch(uid, OperationType.LIST, "playerStatistics")
        )
    }

    fun observeTeamStatistics(teamId: String): Flow<List<TeamStatisticsDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("teamStatistics")
                .whereEqualTo("teamId", teamId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamStatisticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.season }
                }
                .safeCatch(uid, OperationType.LIST, "teamStatistics")
        )
    }

    fun observeTeamMedia(teamId: String): Flow<List<ProfileMediaDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("teamMedia")
                .whereEqualTo("entityId", teamId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProfileMediaDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch(uid, OperationType.LIST, "teamMedia")
        )
    }

    fun observePlayerMedia(playerId: String): Flow<List<ProfileMediaDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("playerMedia")
                .whereEqualTo("entityId", playerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProfileMediaDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .safeCatch(uid, OperationType.LIST, "playerMedia")
        )
    }

    // --- Firebase Storage Image Uploads ---
    suspend fun uploadImage(folder: String, entityId: String, localUri: Uri): Result<String> {
        return try {
            requireUid()
            val safeFolder = folder.replace(Regex("[^a-zA-Z0-9_/-]"), "").ifBlank { "uploads" }
            val safeId = entityId.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "item" }
            val ref = storage.reference.child("sg_football/$safeFolder/${safeId}_${System.currentTimeMillis()}.jpg")
            ref.putFile(localUri).await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Team Mutations ---
    suspend fun createGlobalTeam(
        name: String,
        shortName: String,
        nickname: String = "",
        country: String = "",
        city: String = "",
        stadium: String = "",
        foundedYear: Int = 0,
        category: String = "SENIOR",
        primaryColorHex: String = "#00A8FF",
        logoUrl: String = ""
    ): Result<String> {
        val path = "teams"
        return try {
            val uid = requireUid()
            val cleanName = name.trim()
            require(cleanName.length in 2..80) { "Team name must be 2–80 characters." }
            val cleanShort = shortName.trim().uppercase().ifBlank {
                cleanName.filter { it.isLetterOrDigit() }.take(3).uppercase().ifBlank { "TFC" }
            }.take(8)
            val ref = db.collection("teams").document()
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "managerUid" to uid,
                    "managerUids" to listOf(uid),
                    "managerName" to actorName(),
                    "name" to cleanName,
                    "shortName" to cleanShort,
                    "nickname" to nickname.trim().take(60),
                    "logoUrl" to logoUrl.trim().take(600),
                    "coverImageUrl" to "",
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(80),
                    "foundedYear" to foundedYear.coerceIn(0, 2100),
                    "category" to category,
                    "status" to "ACTIVE",
                    "verified" to false,
                    "stadium" to stadium.trim().take(120),
                    "primaryColorHex" to primaryColorHex.ifBlank { "#00A8FF" }.take(12),
                    "secondaryColorHex" to "#FFFFFF",
                    "followerUids" to emptyList<String>(),
                    "followerCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeProfileAudit("TEAM", ref.id, "TEAM_CREATED", "name=$cleanName")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGlobalTeam(teamId: String, updates: Map<String, Any>): Result<Unit> {
        val path = "teams/$teamId"
        return try {
            requireUid()
            val safe = updates.toMutableMap().apply {
                remove("ownerId")
                remove("createdAt")
                remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("teams").document(teamId).update(safe).await()
            val changed = safe.keys.filterNot { it == "updatedAt" }.joinToString(", ").take(500)
            writeProfileAudit("TEAM", teamId, "TEAM_UPDATED", changed.ifBlank { "profile" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowTeam(team: GlobalTeamDoc): Result<Boolean> {
        val path = "teams/${team.id}"
        return try {
            val uid = requireUid()
            val current = team.followerUids.toMutableSet()
            val nowFollowing = if (uid in current) {
                current.remove(uid)
                false
            } else {
                current.add(uid)
                true
            }
            val list = current.toList().take(500)
            db.collection("teams").document(team.id)
                .update(
                    mapOf(
                        "followerUids" to list,
                        "followerCount" to list.size,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(nowFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Player Mutations ---
    suspend fun createGlobalPlayerForTeam(
        team: GlobalTeamDoc,
        fullName: String,
        nationality: String,
        primaryPosition: String,
        secondaryPositions: List<String>,
        shirtNumber: Int,
        dateOfBirth: String,
        heightCm: Int = 0,
        preferredFoot: String = "RIGHT",
        photoUrl: String = "",
        bio: String = ""
    ): Result<String> {
        val path = "players"
        return try {
            val uid = requireUid()
            val cleanName = fullName.trim()
            require(cleanName.length in 2..80) { "Player name must be 2–80 characters." }
            val safePos = DetailedPosition.fromRaw(primaryPosition).code
            val cleanSec = secondaryPositions.map { DetailedPosition.fromRaw(it).code }.filter { it != safePos }.distinct().take(6)
            val calcAge = ProfileHelpers.calculateAgeFromDob(dateOfBirth, 22)
            val safeShirt = shirtNumber.coerceIn(1, 99)

            val playerRef = db.collection("players").document()
            val linkId = "${team.id}_${playerRef.id}"
            val linkRef = db.collection("teamPlayers").document(linkId)

            val batch = db.batch()
            batch.set(
                playerRef,
                mapOf(
                    "ownerId" to uid,
                    "teamId" to team.id,
                    "teamName" to team.name.take(80),
                    "fullName" to cleanName,
                    "photoUrl" to photoUrl.trim().take(600),
                    "nationality" to nationality.trim().take(60),
                    "position" to safePos,
                    "primaryPosition" to safePos,
                    "secondaryPositions" to cleanSec,
                    "shirtNumber" to safeShirt,
                    "dateOfBirth" to dateOfBirth.trim().take(24),
                    "age" to calcAge,
                    "heightCm" to heightCm.coerceIn(0, 240),
                    "preferredFoot" to preferredFoot,
                    "status" to "ACTIVE",
                    "bio" to bio.trim().take(2000),
                    "previousTeams" to emptyList<String>(),
                    "careerAppearances" to 0,
                    "careerStarts" to 0,
                    "careerMinutesPlayed" to 0,
                    "careerGoals" to 0,
                    "careerAssists" to 0,
                    "careerPenaltyGoals" to 0,
                    "careerFreeKickGoals" to 0,
                    "careerYellowCards" to 0,
                    "careerRedCards" to 0,
                    "careerCleanSheets" to 0,
                    "careerSaves" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                linkRef,
                mapOf(
                    "ownerId" to uid,
                    "teamId" to team.id,
                    "teamName" to team.name.take(80),
                    "playerId" to playerRef.id,
                    "playerName" to cleanName,
                    "photoUrl" to photoUrl.trim().take(600),
                    "nationality" to nationality.trim().take(60),
                    "shirtNumber" to safeShirt,
                    "position" to safePos,
                    "secondaryPositions" to cleanSec,
                    "squadRole" to "RESERVE",
                    "isCaptain" to false,
                    "isViceCaptain" to false,
                    "active" to true,
                    "joinedDate" to todayIso(),
                    "leftDate" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeProfileAudit("PLAYER", playerRef.id, "PLAYER_CREATED", "name=$cleanName, team=${team.name}, pos=$safePos")
            Result.success(playerRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGlobalPlayer(playerId: String, updates: Map<String, Any>): Result<Unit> {
        val path = "players/$playerId"
        return try {
            requireUid()
            val safe = updates.toMutableMap().apply {
                remove("ownerId")
                remove("createdAt")
                remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("players").document(playerId).update(safe).await()
            val changed = safe.keys.filterNot { it == "updatedAt" }.joinToString(", ").take(500)
            writeProfileAudit("PLAYER", playerId, "PLAYER_UPDATED", changed.ifBlank { "profile" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Squad Management (Link, Captaincy, Remove Preserving History, Transfer) ---
    suspend fun addExistingPlayerToTeam(
        team: GlobalTeamDoc,
        player: GlobalPlayerDoc,
        shirtNumber: Int,
        position: String,
        squadRole: String = "RESERVE"
    ): Result<Unit> {
        val linkId = "${team.id}_${player.id}"
        return try {
            val uid = requireUid()
            val safePos = DetailedPosition.fromRaw(position).code
            val safeShirt = shirtNumber.coerceIn(1, 99)
            db.collection("teamPlayers").document(linkId).set(
                mapOf(
                    "ownerId" to uid,
                    "teamId" to team.id,
                    "teamName" to team.name.take(80),
                    "playerId" to player.id,
                    "playerName" to player.fullName.take(80),
                    "photoUrl" to player.photoUrl.take(600),
                    "nationality" to player.nationality.take(60),
                    "shirtNumber" to safeShirt,
                    "position" to safePos,
                    "secondaryPositions" to player.secondaryPositions.take(6),
                    "squadRole" to squadRole,
                    "isCaptain" to false,
                    "isViceCaptain" to false,
                    "active" to true,
                    "joinedDate" to todayIso(),
                    "leftDate" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            writeProfileAudit("SQUAD", team.id, "SQUAD_PLAYER_ADDED", "player=${player.fullName}, #$safeShirt, $safePos")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "teamPlayers/$linkId")
            Result.failure(e)
        }
    }

    suspend fun updateSquadMember(
        teamId: String,
        link: TeamPlayerLinkDoc,
        shirtNumber: Int,
        position: String,
        isCaptain: Boolean,
        isViceCaptain: Boolean,
        allTeamLinks: List<TeamPlayerLinkDoc>
    ): Result<Unit> {
        return try {
            requireUid()
            val batch = db.batch()
            // Clear existing captain/VC on this team if promoting a new one
            if (isCaptain) {
                allTeamLinks.filter { it.id != link.id && it.isCaptain }.forEach { other ->
                    batch.update(
                        db.collection("teamPlayers").document(other.id),
                        mapOf("isCaptain" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            if (isViceCaptain) {
                allTeamLinks.filter { it.id != link.id && it.isViceCaptain }.forEach { other ->
                    batch.update(
                        db.collection("teamPlayers").document(other.id),
                        mapOf("isViceCaptain" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            val safePos = DetailedPosition.fromRaw(position).code
            batch.update(
                db.collection("teamPlayers").document(link.id),
                mapOf(
                    "shirtNumber" to shirtNumber.coerceIn(1, 99),
                    "position" to safePos,
                    "isCaptain" to isCaptain,
                    "isViceCaptain" to isViceCaptain,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeProfileAudit(
                "SQUAD",
                teamId,
                "SQUAD_MEMBER_UPDATED",
                "player=${link.playerName}, #$shirtNumber, $safePos, C=$isCaptain, VC=$isViceCaptain"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teamPlayers/${link.id}")
            Result.failure(e)
        }
    }

    /** Removes a player from the active squad WITHOUT deleting global profile or history. */
    suspend fun removePlayerFromTeam(link: TeamPlayerLinkDoc): Result<Unit> {
        return try {
            requireUid()
            db.collection("teamPlayers").document(link.id).update(
                mapOf(
                    "active" to false,
                    "isCaptain" to false,
                    "isViceCaptain" to false,
                    "leftDate" to todayIso(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeProfileAudit("SQUAD", link.teamId, "SQUAD_PLAYER_REMOVED", "player=${link.playerName} (history preserved)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teamPlayers/${link.id}")
            Result.failure(e)
        }
    }

    /** Atomically transfers a player between teams while preserving previous team history & match stats. */
    suspend fun transferPlayer(
        player: GlobalPlayerDoc,
        fromTeamId: String,
        fromTeamName: String,
        toTeam: GlobalTeamDoc,
        newShirtNumber: Int,
        season: String,
        transferType: String,
        feeLabel: String,
        notes: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val today = todayIso()
            val batch = db.batch()

            // Deactivate old link (keeps spell in Career timeline)
            if (fromTeamId.isNotBlank() && fromTeamId != toTeam.id) {
                val oldLinkRef = db.collection("teamPlayers").document("${fromTeamId}_${player.id}")
                batch.set(
                    oldLinkRef,
                    mapOf(
                        "ownerId" to uid,
                        "teamId" to fromTeamId,
                        "teamName" to fromTeamName.take(80),
                        "playerId" to player.id,
                        "playerName" to player.fullName.take(80),
                        "active" to false,
                        "isCaptain" to false,
                        "isViceCaptain" to false,
                        "leftDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            }

            // Activate new link
            val newLinkRef = db.collection("teamPlayers").document("${toTeam.id}_${player.id}")
            val safeShirt = newShirtNumber.coerceIn(1, 99)
            batch.set(
                newLinkRef,
                mapOf(
                    "ownerId" to uid,
                    "teamId" to toTeam.id,
                    "teamName" to toTeam.name.take(80),
                    "playerId" to player.id,
                    "playerName" to player.fullName.take(80),
                    "photoUrl" to player.photoUrl.take(600),
                    "nationality" to player.nationality.take(60),
                    "shirtNumber" to safeShirt,
                    "position" to player.effectivePrimaryPosition(),
                    "secondaryPositions" to player.secondaryPositions.take(6),
                    "squadRole" to "RESERVE",
                    "isCaptain" to false,
                    "isViceCaptain" to false,
                    "active" to true,
                    "joinedDate" to today,
                    "leftDate" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            // Update global player's current club & append previous club
            val prevClubs = (player.previousTeams + listOfNotNull(fromTeamName.takeIf { it.isNotBlank() && it != toTeam.name })).distinct().take(30)
            batch.update(
                db.collection("players").document(player.id),
                mapOf(
                    "teamId" to toTeam.id,
                    "teamName" to toTeam.name.take(80),
                    "shirtNumber" to safeShirt,
                    "previousTeams" to prevClubs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Immutable transfer record
            val trRef = db.collection("playerTransfers").document()
            batch.set(
                trRef,
                mapOf(
                    "playerId" to player.id,
                    "playerName" to player.fullName.take(80),
                    "fromTeamId" to fromTeamId,
                    "fromTeamName" to fromTeamName.ifBlank { "Free Agent" }.take(80),
                    "toTeamId" to toTeam.id,
                    "toTeamName" to toTeam.name.take(80),
                    "season" to season.ifBlank { "2026/27" }.take(24),
                    "transferDate" to today,
                    "transferType" to transferType,
                    "feeLabel" to feeLabel.ifBlank { "Free Transfer" }.take(60),
                    "notes" to notes.trim().take(300),
                    "authorizedBy" to uid,
                    "authorizedByName" to actorName(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            writeProfileAudit(
                "TRANSFER",
                player.id,
                "PLAYER_TRANSFERRED",
                "${player.fullName}: ${fromTeamName.ifBlank { "Free Agent" }} -> ${toTeam.name} (#$safeShirt, $transferType)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "playerTransfers")
            Result.failure(e)
        }
    }

    // --- Media Galleries ---
    suspend fun addMedia(
        collectionName: String, // "teamMedia" or "playerMedia"
        entityId: String,
        title: String,
        description: String,
        mediaType: String,
        category: String,
        mediaUrl: String,
        managerUids: List<String> = emptyList()
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanUrl = mediaUrl.trim()
            require(ProfileHelpers.isValidHttpsUrl(cleanUrl)) { "Media URL must start with https://" }
            val ref = db.collection(collectionName).document()
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "entityId" to entityId,
                    "managerUids" to (managerUids + uid).distinct().take(20),
                    "title" to title.trim().ifBlank { "SG Football Media" }.take(120),
                    "description" to description.trim().take(400),
                    "mediaType" to if (mediaType == "VIDEO") "VIDEO" else "PHOTO",
                    "category" to category.trim().ifBlank { "Match Photo" }.take(40),
                    "mediaUrl" to cleanUrl.take(600),
                    "uploaderName" to actorName(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, collectionName)
            Result.failure(e)
        }
    }

    suspend fun deleteMedia(collectionName: String, mediaId: String): Result<Unit> {
        return try {
            requireUid()
            db.collection(collectionName).document(mediaId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$collectionName/$mediaId")
            Result.failure(e)
        }
    }

    private suspend fun writeProfileAudit(entityType: String, entityId: String, action: String, changedFields: String) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            db.collection("profileAuditLogs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actorName(),
                    "entityType" to entityType,
                    "entityId" to entityId,
                    "action" to action.take(60),
                    "changedFields" to changedFields.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    companion object {
        const val PLATFORM_OWNER_EMAIL = "surahatagumaneh50@gmail.com"

        fun isPlatformAdminUser(auth: FirebaseAuth): Boolean {
            val user = auth.currentUser ?: return false
            return user.isEmailVerified && user.email.equals(PLATFORM_OWNER_EMAIL, ignoreCase = true)
        }

        fun canEditTeam(team: GlobalTeamDoc?, uid: String?, isAdmin: Boolean): Boolean {
            if (team == null || uid.isNullOrBlank()) return false
            if (isAdmin) return true
            return team.ownerId == uid || team.managerUid == uid || uid in team.managerUids
        }

        fun canEditPlayer(player: GlobalPlayerDoc?, team: GlobalTeamDoc?, uid: String?, isAdmin: Boolean): Boolean {
            if (player == null || uid.isNullOrBlank()) return false
            if (isAdmin) return true
            if (player.ownerId == uid) return true
            return canEditTeam(team, uid, false)
        }
    }
}
