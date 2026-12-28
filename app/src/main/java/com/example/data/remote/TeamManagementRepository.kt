package com.example.data.remote

import com.example.data.model.ActivityLogDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.OrgMediaDoc
import com.example.data.model.OrganizationCustomRoleDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.RegistrationRequestStatus
import com.example.data.model.TeamInvitationDoc
import com.example.data.model.TeamManagementRole
import com.example.data.model.TeamMemberDoc
import com.example.data.model.TeamNewsDoc
import com.example.data.model.TeamNewsStatus
import com.example.data.model.TeamOwnershipDoc
import com.example.data.model.TeamRegistrationRequestDoc
import com.example.data.model.TeamSecurityCodeDoc
import com.example.data.model.TournamentDoc
import com.example.domain.SecurityCodeUtil
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class GeneratedSecurityCodeResult(
    val codeId: String,
    val plaintextCodeOnce: String,
    val hintLast4: String,
    val expiresAtSeconds: Long
)

data class UserSearchResult(
    val uid: String,
    val displayName: String,
    val username: String,
    val email: String
)

/**
 * Multi-team, multi-organisation & tournament registration repository.
 * Uses Firestore transactions for ownership transfers, team manager revocations,
 * and tournament registration approvals (reusing permanent global teamIds).
 */
class TeamManagementRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun actorName(): String =
        (auth.currentUser?.displayName?.ifBlank { auth.currentUser?.email ?: "User" } ?: "User").take(80)

    private fun <T> Flow<T>.logFs(uid: String, op: OperationType, path: String): Flow<T> =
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

    // --- Real-time Observers ---

    fun observeMyTeamMemberships(userId: String): Flow<List<TeamMemberDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamMembers")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamMemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "ACTIVE" }
                }
                .logFs(uid, OperationType.LIST, "teamMembers")
        )
    }

    fun observeTeamMembers(teamId: String): Flow<List<TeamMemberDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamMembers")
                .whereEqualTo("teamId", teamId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamMemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.role != TeamManagementRole.TEAM_OWNER.name }
                }
                .logFs(uid, OperationType.LIST, "teamMembers")
        )
    }

    fun observeTeamInvitations(teamId: String): Flow<List<TeamInvitationDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamInvitations")
                .whereEqualTo("teamId", teamId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamInvitationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamInvitations")
        )
    }

    fun observeMyIncomingTeamInvitations(email: String): Flow<List<TeamInvitationDoc>> = flow {
        val uid = requireUserId()
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("teamInvitations")
                .whereEqualTo("inviteeEmail", cleanEmail)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamInvitationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "PENDING" }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamInvitations")
        )
    }

    fun observeTeamSecurityCodes(teamId: String): Flow<List<TeamSecurityCodeDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamSecurityCodes")
                .whereEqualTo("teamId", teamId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamSecurityCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamSecurityCodes")
        )
    }

    fun observeTeamRegistrationRequests(teamId: String): Flow<List<TeamRegistrationRequestDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamRegistrationRequests")
                .whereEqualTo("teamId", teamId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamRegistrationRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamRegistrationRequests")
        )
    }

    fun observeOrgRegistrationRequests(orgId: String): Flow<List<TeamRegistrationRequestDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamRegistrationRequests")
                .whereEqualTo("organizationId", orgId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamRegistrationRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamRegistrationRequests")
        )
    }

    fun observeTeamNews(teamId: String, includeDrafts: Boolean): Flow<List<TeamNewsDoc>> = flow {
        val baseQuery = if (includeDrafts) {
            db.collection("teamNews").whereEqualTo("teamId", teamId)
        } else {
            db.collection("teamNews").whereEqualTo("teamId", teamId).whereEqualTo("status", "PUBLISHED")
        }
        emitAll(
            baseQuery.snapshots()
                .map { snap ->
                    snap.toObjects(TeamNewsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.publishedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    fun observeOrgMedia(orgId: String): Flow<List<OrgMediaDoc>> = flow {
        emitAll(
            db.collection("organisationMedia")
                .whereEqualTo("organizationId", orgId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrgMediaDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    fun observeTeamActivityLogs(teamId: String): Flow<List<ActivityLogDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("activityLogs")
                .whereEqualTo("teamId", teamId)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "activityLogs")
        )
    }

    fun observeAllAdminOwnerships(): Flow<List<TeamOwnershipDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamOwnerships")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamOwnershipDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamOwnerships")
        )
    }

    fun observeAllAdminSecurityCodes(): Flow<List<TeamSecurityCodeDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamSecurityCodes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamSecurityCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamSecurityCodes")
        )
    }

    fun observeAllAdminRegistrationRequests(): Flow<List<TeamRegistrationRequestDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teamRegistrationRequests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamRegistrationRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "teamRegistrationRequests")
        )
    }

    fun observeRecentActivityLogs(): Flow<List<ActivityLogDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("activityLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFs(uid, OperationType.LIST, "activityLogs")
        )
    }

    // --- Immutable Audit Trail Helper ---

    private suspend fun writeLog(
        scopeType: String,
        scopeId: String,
        teamId: String = "",
        organizationId: String = "",
        tournamentId: String = "",
        action: String,
        targetType: String = "",
        targetId: String = "",
        summary: String,
        outcome: String = "SUCCESS",
        previousValue: String = "",
        newValue: String = "",
        actorRole: String = ""
    ) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            db.collection("activityLogs").document().set(
                mapOf(
                    "scopeType" to scopeType,
                    "scopeId" to scopeId,
                    "teamId" to teamId,
                    "organizationId" to organizationId,
                    "tournamentId" to tournamentId,
                    "actorUid" to uid,
                    "actorName" to actorName(),
                    "actorRole" to actorRole.take(40),
                    "action" to action.take(80),
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(500),
                    "outcome" to outcome,
                    "previousValue" to previousValue.take(240),
                    "newValue" to newValue.take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- User Search (by username or email; never duplicates accounts) ---

    suspend fun searchExistingUsers(queryText: String): Result<List<UserSearchResult>> = try {
        requireUserId()
        val q = queryText.trim().lowercase()
        if (q.length < 2) return Result.success(emptyList())
        val snap = db.collection("users").limit(80).get().await()
        val results = snap.documents.mapNotNull { d ->
            val uid = d.id
            val displayName = d.getString("displayName") ?: d.getString("fullName") ?: ""
            val username = d.getString("username") ?: ""
            val email = d.getString("email") ?: ""
            val hay = "$displayName $username $email".lowercase()
            if (hay.contains(q)) UserSearchResult(uid, displayName.ifBlank { username.ifBlank { email } }, username, email)
            else null
        }.take(15)
        Result.success(results)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Team Ownership & Settings ---

    suspend fun updateTeamGovernanceSettings(
        team: GlobalTeamDoc,
        registrationPolicy: String,
        requireNewsApproval: Boolean,
        organizationId: String
    ): Result<Unit> = try {
        requireUserId()
        require(registrationPolicy in listOf("OPEN", "APPROVAL_REQUIRED", "CODE_REQUIRED"))
        db.collection("teams").document(team.id).update(
            mapOf(
                "registrationPolicy" to registrationPolicy,
                "requireNewsApproval" to requireNewsApproval,
                "organizationId" to organizationId.trim().take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeLog(
            scopeType = "TEAM",
            scopeId = team.id,
            teamId = team.id,
            organizationId = organizationId,
            action = "TEAM_SETTINGS_UPDATED",
            targetType = "TEAM",
            targetId = team.id,
            summary = "Updated policy to $registrationPolicy, news approval=$requireNewsApproval"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun transferTeamOwnership(
        team: GlobalTeamDoc,
        newOwnerUid: String,
        newOwnerName: String,
        newOwnerEmail: String,
        reason: String = "Ownership transfer"
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(newOwnerUid.isNotBlank() && newOwnerUid != team.ownerId) { "Select a different target user." }

        val teamRef = db.collection("teams").document(team.id)
        val ownershipRef = db.collection("teamOwnerships").document(team.id)
        val newOwnerMemberRef = db.collection("teamMembers").document("${team.id}_$newOwnerUid")
        val oldOwnerMemberRef = db.collection("teamMembers").document("${team.id}_${team.ownerId}")

        db.runTransaction { tx ->
            val snap = tx.get(teamRef)
            val currentOwner = snap.getString("ownerId") ?: ""
            tx.update(
                teamRef,
                mapOf(
                    "ownerId" to newOwnerUid,
                    "managerUids" to FieldValue.arrayUnion(newOwnerUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                ownershipRef,
                mapOf(
                    "teamId" to team.id,
                    "teamName" to team.name.take(80),
                    "ownerUid" to newOwnerUid,
                    "ownerName" to newOwnerName.take(80),
                    "ownerEmail" to newOwnerEmail.take(160),
                    "organizationId" to team.organizationId,
                    "previousOwnerUid" to currentOwner,
                    "disputeStatus" to "RESOLVED",
                    "disputeNotes" to reason.take(300),
                    "assignedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                newOwnerMemberRef,
                mapOf(
                    "teamId" to team.id,
                    "teamName" to team.name.take(80),
                    "userId" to newOwnerUid,
                    "displayName" to newOwnerName.take(80),
                    "email" to newOwnerEmail.take(160),
                    "role" to TeamManagementRole.TEAM_OWNER.name,
                    "permissions" to TeamManagementRole.TEAM_OWNER.defaultPermissions,
                    "canEditSensitiveInfo" to true,
                    "status" to "ACTIVE",
                    "invitedByUid" to uid,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (currentOwner.isNotBlank() && currentOwner != newOwnerUid) {
                tx.set(
                    oldOwnerMemberRef,
                    mapOf(
                        "teamId" to team.id,
                        "teamName" to team.name.take(80),
                        "userId" to currentOwner,
                        "role" to TeamManagementRole.TEAM_ADMIN.name,
                        "permissions" to TeamManagementRole.TEAM_ADMIN.defaultPermissions,
                        "canEditSensitiveInfo" to false,
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()

        writeLog(
            scopeType = "TEAM",
            scopeId = team.id,
            teamId = team.id,
            action = "TEAM_OWNERSHIP_TRANSFERRED",
            targetType = "USER",
            targetId = newOwnerUid,
            summary = "Transferred ownership of ${team.name} to $newOwnerName ($reason)",
            previousValue = team.ownerId,
            newValue = newOwnerUid
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setTeamOwnershipDispute(
        teamId: String,
        teamName: String,
        disputeStatus: String,
        notes: String
    ): Result<Unit> = try {
        requireUserId()
        db.collection("teamOwnerships").document(teamId).update(
            mapOf(
                "disputeStatus" to disputeStatus,
                "disputeNotes" to notes.take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeLog(
            scopeType = "PLATFORM",
            scopeId = teamId,
            teamId = teamId,
            action = "TEAM_DISPUTE_UPDATED",
            targetType = "TEAM",
            targetId = teamId,
            summary = "Dispute status for $teamName set to $disputeStatus"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Team Managers & Invitations ---

    suspend fun sendTeamInvitation(
        team: GlobalTeamDoc,
        inviteeEmail: String,
        inviteeUid: String,
        inviteeUsername: String,
        inviteType: String,
        role: TeamManagementRole,
        permissions: List<String>,
        expiryDays: Int = 7
    ): Result<String> = try {
        val uid = requireUserId()
        require(role != TeamManagementRole.TEAM_OWNER) { "Cannot invite directly as Team Owner." }
        val cleanEmail = inviteeEmail.trim().lowercase()
        val cleanUser = inviteeUsername.trim().lowercase()
        if (inviteType == "EMAIL") {
            require(cleanEmail.contains("@") && cleanEmail.length in 5..160) { "Enter a valid email address." }
        }
        val token = SecurityCodeUtil.generateInviteToken(24)
        val expiresAt = Timestamp(Timestamp.now().seconds + (expiryDays.coerceIn(1, 30) * 86400L), 0)
        val ref = db.collection("teamInvitations").document()
        ref.set(
            mapOf(
                "teamId" to team.id,
                "teamName" to team.name.take(80),
                "inviterUid" to uid,
                "inviterName" to actorName(),
                "inviteeUid" to inviteeUid.trim(),
                "inviteeUsername" to cleanUser,
                "inviteeEmail" to cleanEmail,
                "inviteType" to inviteType,
                "role" to role.name,
                "permissions" to permissions.distinct(),
                "inviteToken" to token,
                "status" to "PENDING",
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeLog(
            scopeType = "TEAM",
            scopeId = team.id,
            teamId = team.id,
            action = "TEAM_INVITE_SENT",
            targetType = "INVITATION",
            targetId = ref.id,
            summary = "Invited ${cleanEmail.ifBlank { "@$cleanUser" }} as ${role.label}"
        )
        Result.success(token)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun respondToTeamInvitation(invite: TeamInvitationDoc, accept: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val inviteRef = db.collection("teamInvitations").document(invite.id)
        val nextStatus = if (accept) "ACCEPTED" else "REJECTED"

        val batch = db.batch()
        batch.update(
            inviteRef,
            mapOf(
                "status" to nextStatus,
                "inviteeUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (accept) {
            val memberRef = db.collection("teamMembers").document("${invite.teamId}_$uid")
            batch.set(
                memberRef,
                mapOf(
                    "teamId" to invite.teamId,
                    "teamName" to invite.teamName.take(80),
                    "userId" to uid,
                    "username" to invite.inviteeUsername,
                    "displayName" to actorName(),
                    "email" to (auth.currentUser?.email ?: invite.inviteeEmail).take(160),
                    "role" to invite.role,
                    "permissions" to invite.permissions,
                    "canEditSensitiveInfo" to false,
                    "status" to "ACTIVE",
                    "invitedByUid" to invite.inviterUid,
                    "inviteId" to invite.id,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("teams").document(invite.teamId),
                mapOf(
                    "managerUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        writeLog(
            scopeType = "TEAM",
            scopeId = invite.teamId,
            teamId = invite.teamId,
            action = if (accept) "TEAM_INVITE_ACCEPTED" else "TEAM_INVITE_REJECTED",
            targetType = "INVITATION",
            targetId = invite.id,
            summary = "${actorName()} ${nextStatus.lowercase()} ${invite.role} invite for ${invite.teamName}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun revokeTeamInvitation(invite: TeamInvitationDoc): Result<Unit> = try {
        requireUserId()
        db.collection("teamInvitations").document(invite.id).update(
            mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        writeLog(
            scopeType = "TEAM",
            scopeId = invite.teamId,
            teamId = invite.teamId,
            action = "TEAM_INVITE_REVOKED",
            targetType = "INVITATION",
            targetId = invite.id,
            summary = "Revoked invite for ${invite.inviteeEmail.ifBlank { invite.inviteeUsername }}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateTeamMemberRole(
        member: TeamMemberDoc,
        newRole: TeamManagementRole,
        permissions: List<String>,
        canEditSensitiveInfo: Boolean
    ): Result<Unit> = try {
        requireUserId()
        require(member.role != TeamManagementRole.TEAM_OWNER.name) { "Use Ownership Transfer to change the Team Owner." }
        require(newRole != TeamManagementRole.TEAM_OWNER) { "Cannot promote directly to Team Owner." }
        db.collection("teamMembers").document(member.id).update(
            mapOf(
                "role" to newRole.name,
                "permissions" to permissions.distinct(),
                "canEditSensitiveInfo" to canEditSensitiveInfo,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeLog(
            scopeType = "TEAM",
            scopeId = member.teamId,
            teamId = member.teamId,
            action = "TEAM_MANAGER_ROLE_UPDATED",
            targetType = "USER",
            targetId = member.userId,
            summary = "Updated ${member.displayName} role to ${newRole.label}",
            previousValue = member.role,
            newValue = newRole.name
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Immediate manager revocation: marks member doc REVOKED and removes UID from teams.managerUids. */
    suspend fun revokeTeamMember(member: TeamMemberDoc): Result<Unit> = try {
        requireUserId()
        require(member.role != TeamManagementRole.TEAM_OWNER.name) { "Cannot revoke the Team Owner." }
        val batch = db.batch()
        batch.delete(db.collection("teamMembers").document(member.id))
        batch.update(
            db.collection("teams").document(member.teamId),
            mapOf(
                "managerUids" to FieldValue.arrayRemove(member.userId),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        writeLog(
            scopeType = "TEAM",
            scopeId = member.teamId,
            teamId = member.teamId,
            action = "TEAM_MANAGER_REVOKED",
            targetType = "USER",
            targetId = member.userId,
            summary = "Immediately revoked ${member.displayName} (${member.role}) access"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Hashed Team Security Codes (Plaintext shown ONCE, never stored!) ---

    suspend fun generateSecurityCode(
        team: GlobalTeamDoc,
        label: String,
        maxUses: Int,
        expiryDays: Int
    ): Result<GeneratedSecurityCodeResult> = try {
        val uid = requireUserId()
        val plaintext = SecurityCodeUtil.generateTeamCode("SG")
        val salt = SecurityCodeUtil.generateSalt()
        val hash = SecurityCodeUtil.hashCodeWithSalt(plaintext, salt)
        val hint = SecurityCodeUtil.hintLast4(plaintext)
        val expiresAtSec = Timestamp.now().seconds + (expiryDays.coerceIn(1, 90) * 86400L)

        val ref = db.collection("teamSecurityCodes").document()
        ref.set(
            mapOf(
                "teamId" to team.id,
                "teamName" to team.name.take(80),
                "ownerUid" to team.ownerId,
                "label" to label.trim().ifBlank { "Tournament Registration Code" }.take(80),
                "codeHash" to hash,
                "codeSalt" to salt,
                "codeHintLast4" to hint,
                "maxUses" to maxUses.coerceIn(1, 500).toLong(),
                "usesCount" to 0L,
                "failedAttempts" to 0L,
                "status" to "ACTIVE",
                "revokedReason" to "",
                "expiresAt" to Timestamp(expiresAtSec, 0),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        writeLog(
            scopeType = "TEAM",
            scopeId = team.id,
            teamId = team.id,
            action = "SECURITY_CODE_GENERATED",
            targetType = "SECURITY_CODE",
            targetId = ref.id,
            summary = "Generated hashed code ending ****$hint (maxUses=$maxUses, expires=${expiryDays}d)"
        )
        Result.success(GeneratedSecurityCodeResult(ref.id, plaintext, hint, expiresAtSec))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun revokeSecurityCode(code: TeamSecurityCodeDoc, reason: String): Result<Unit> = try {
        requireUserId()
        db.collection("teamSecurityCodes").document(code.id).update(
            mapOf(
                "status" to "REVOKED",
                "revokedReason" to reason.trim().ifBlank { "Revoked by owner/admin" }.take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeLog(
            scopeType = "TEAM",
            scopeId = code.teamId,
            teamId = code.teamId,
            action = "SECURITY_CODE_REVOKED",
            targetType = "SECURITY_CODE",
            targetId = code.id,
            summary = "Revoked code ****${code.codeHintLast4}: $reason",
            outcome = "WARNING"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Tournament Registration Request Workflow (Reuses Global Team ID) ---

    suspend fun submitTeamRegistrationRequest(
        tournament: TournamentDoc,
        team: GlobalTeamDoc,
        organizationName: String,
        message: String,
        providedCode: String
    ): Result<String> = try {
        val uid = requireUserId()
        val needsCode = team.registrationPolicy == "CODE_REQUIRED"
        var codeVerified = false
        var matchedCodeId = ""

        // If user is the team owner or admin attempting a code check, we can verify hash immediately.
        // Non-owners CANNOT read teamSecurityCodes (zero-trust); their request is queued for owner verification.
        if (providedCode.isNotBlank() && (team.ownerId == uid)) {
            val codesSnap = db.collection("teamSecurityCodes")
                .whereEqualTo("teamId", team.id)
                .whereEqualTo("status", "ACTIVE")
                .get().await()
            val nowSec = Timestamp.now().seconds
            val match = codesSnap.documents.firstOrNull { d ->
                val exp = d.getTimestamp("expiresAt")?.seconds ?: 0L
                val maxUses = d.getLong("maxUses") ?: 1L
                val uses = d.getLong("usesCount") ?: 0L
                val locked = d.getTimestamp("lockedUntil")?.seconds ?: 0L
                val salt = d.getString("codeSalt") ?: ""
                val hash = d.getString("codeHash") ?: ""
                exp > nowSec && uses < maxUses && locked <= nowSec && SecurityCodeUtil.verifyCode(providedCode, salt, hash)
            }
            if (match != null) {
                codeVerified = true
                matchedCodeId = match.id
                db.collection("teamSecurityCodes").document(match.id).update(
                    mapOf(
                        "usesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                writeLog(
                    scopeType = "TEAM",
                    scopeId = team.id,
                    teamId = team.id,
                    tournamentId = tournament.id,
                    action = "SECURITY_CODE_FAILED",
                    targetType = "TEAM",
                    targetId = team.id,
                    summary = "Invalid/expired security code attempt for ${team.name} -> ${tournament.name}",
                    outcome = "FAILED"
                )
            }
        }

        val initialStatus = if (needsCode && !codeVerified) {
            RegistrationRequestStatus.AUTHORIZATION_REQUIRED.name
        } else {
            RegistrationRequestStatus.PENDING_APPROVAL.name
        }

        val ref = db.collection("teamRegistrationRequests").document()
        ref.set(
            mapOf(
                "tournamentId" to tournament.id,
                "tournamentName" to tournament.name.take(100),
                "organizationId" to tournament.organizationId,
                "organizationName" to organizationName.take(100),
                "teamId" to team.id,
                "teamName" to team.name.take(80),
                "teamOwnerUid" to team.ownerId,
                "requestedByUid" to uid,
                "requestedByName" to actorName(),
                "requestedByEmail" to (auth.currentUser?.email ?: "").take(160),
                "message" to message.trim().take(600),
                "securityCodeId" to matchedCodeId,
                "codeVerified" to codeVerified,
                "status" to initialStatus,
                "decisionReason" to "",
                "decidedByUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        writeLog(
            scopeType = "TEAM",
            scopeId = team.id,
            teamId = team.id,
            organizationId = tournament.organizationId,
            tournamentId = tournament.id,
            action = "TEAM_REGISTRATION_REQUESTED",
            targetType = "TOURNAMENT",
            targetId = tournament.id,
            summary = "Requested ${team.name} registration in ${tournament.name} (status=$initialStatus, codeVerified=$codeVerified)"
        )
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Approves/rejects/suspends a tournament registration request.
     * On APPROVED, transactionally registers the PERMANENT global teamId inside
     * `tournaments/{tournamentId}/teams/{teamId}` without duplicating `/teams`.
     */
    suspend fun decideRegistrationRequest(
        req: TeamRegistrationRequestDoc,
        decision: RegistrationRequestStatus,
        reason: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val reqRef = db.collection("teamRegistrationRequests").document(req.id)
        val teamRef = db.collection("teams").document(req.teamId)
        val tournTeamRef = db.collection("tournaments").document(req.tournamentId)
            .collection("teams").document(req.teamId)

        if (decision == RegistrationRequestStatus.APPROVED) {
            db.runTransaction { tx ->
                val globalTeamSnap = tx.get(teamRef)
                val tName = globalTeamSnap.getString("name") ?: req.teamName
                val tShort = globalTeamSnap.getString("shortName") ?: tName.take(3).uppercase()
                val tLogo = globalTeamSnap.getString("logoUrl") ?: ""
                val tCountry = globalTeamSnap.getString("country") ?: ""
                val tColor = globalTeamSnap.getString("primaryColorHex") ?: "#00A8FF"
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to decision.name,
                        "decisionReason" to reason.trim().take(300),
                        "decidedByUid" to uid,
                        "decidedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    tournTeamRef,
                    mapOf(
                        "globalTeamId" to req.teamId,
                        "tournamentId" to req.tournamentId,
                        "ownerId" to (globalTeamSnap.getString("ownerId") ?: req.teamOwnerUid),
                        "name" to tName,
                        "shortName" to tShort,
                        "logoUrl" to tLogo,
                        "country" to tCountry,
                        "primaryColorHex" to tColor,
                        "registrationStatus" to "APPROVED",
                        "visibility" to "PUBLIC",
                        "group" to "A",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        } else {
            reqRef.update(
                mapOf(
                    "status" to decision.name,
                    "decisionReason" to reason.trim().take(300),
                    "decidedByUid" to uid,
                    "decidedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        writeLog(
            scopeType = "TEAM",
            scopeId = req.teamId,
            teamId = req.teamId,
            organizationId = req.organizationId,
            tournamentId = req.tournamentId,
            action = "TEAM_REGISTRATION_${decision.name}",
            targetType = "REGISTRATION_REQUEST",
            targetId = req.id,
            summary = "${decision.label} ${req.teamName} for ${req.tournamentName}: $reason"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Team News & Announcements ---

    suspend fun saveTeamNews(
        team: GlobalTeamDoc,
        title: String,
        summary: String,
        body: String,
        category: String,
        coverImageUrl: String,
        desiredStatus: TeamNewsStatus
    ): Result<String> = try {
        val uid = requireUserId()
        require(title.trim().length in 3..160) { "Headline must be 3–160 characters." }
        require(body.trim().length in 5..8000) { "Article body must be at least 5 characters." }
        val finalStatus = if (desiredStatus == TeamNewsStatus.PUBLISHED && team.requireNewsApproval && team.ownerId != uid) {
            TeamNewsStatus.PENDING_APPROVAL
        } else desiredStatus

        val ref = db.collection("teamNews").document()
        val data = mutableMapOf<String, Any>(
            "teamId" to team.id,
            "teamName" to team.name.take(80),
            "organizationId" to team.organizationId,
            "tournamentIds" to emptyList<String>(),
            "title" to title.trim().take(160),
            "summary" to summary.trim().take(320),
            "body" to body.trim().take(8000),
            "category" to category.ifBlank { "ANNOUNCEMENT" },
            "coverImageUrl" to coverImageUrl.trim().take(600),
            "status" to finalStatus.name,
            "visibility" to "PUBLIC",
            "authorUid" to uid,
            "authorName" to actorName(),
            "approvedByUid" to if (finalStatus == TeamNewsStatus.PUBLISHED) uid else "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (finalStatus == TeamNewsStatus.PUBLISHED) data["publishedAt"] = FieldValue.serverTimestamp()
        ref.set(data).await()
        writeLog(
            scopeType = "TEAM",
            scopeId = team.id,
            teamId = team.id,
            action = "TEAM_NEWS_${finalStatus.name}",
            targetType = "TEAM_NEWS",
            targetId = ref.id,
            summary = "Team news \"${title.trim().take(60)}\" saved as ${finalStatus.label}"
        )
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setTeamNewsStatus(news: TeamNewsDoc, newStatus: TeamNewsStatus): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == TeamNewsStatus.PUBLISHED) {
            updates["publishedAt"] = FieldValue.serverTimestamp()
            updates["approvedByUid"] = uid
        }
        db.collection("teamNews").document(news.id).update(updates).await()
        writeLog(
            scopeType = "TEAM",
            scopeId = news.teamId,
            teamId = news.teamId,
            action = "TEAM_NEWS_${newStatus.name}",
            targetType = "TEAM_NEWS",
            targetId = news.id,
            summary = "Set \"${news.title.take(60)}\" to ${newStatus.label}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteTeamNews(news: TeamNewsDoc): Result<Unit> = try {
        requireUserId()
        db.collection("teamNews").document(news.id).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Organisation Custom Roles (Enhanced with Scopes & Visuals) ---

    suspend fun saveScopedCustomRole(
        org: OrganizationDoc,
        name: String,
        description: String,
        iconName: String,
        colorHex: String,
        scopeType: String,
        scopedTeamIds: List<String>,
        scopedTournamentIds: List<String>,
        scopedDepartment: String,
        permissions: List<String>
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(name.trim().length in 2..40) { "Role name must be 2–40 characters." }
        val ref = db.collection("organizationRoles").document()
        ref.set(
            mapOf(
                "organizationId" to org.id,
                "ownerId" to uid,
                "name" to name.trim().take(40),
                "description" to description.trim().take(200),
                "iconName" to iconName.take(32),
                "colorHex" to colorHex.take(12),
                "scopeType" to scopeType,
                "scopedTeamIds" to scopedTeamIds.distinct().take(100),
                "scopedTournamentIds" to scopedTournamentIds.distinct().take(100),
                "scopedDepartment" to scopedDepartment.trim().take(60),
                "permissions" to permissions.distinct(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeLog(
            scopeType = "ORGANIZATION",
            scopeId = org.id,
            organizationId = org.id,
            action = "ORG_CUSTOM_ROLE_CREATED",
            targetType = "ROLE",
            targetId = ref.id,
            summary = "Created custom role \"$name\" (scope=$scopeType, ${permissions.size} perms)"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCustomRole(role: OrganizationCustomRoleDoc): Result<Unit> = try {
        requireUserId()
        db.collection("organizationRoles").document(role.id).delete().await()
        writeLog(
            scopeType = "ORGANIZATION",
            scopeId = role.organizationId,
            organizationId = role.organizationId,
            action = "ORG_CUSTOM_ROLE_DELETED",
            targetType = "ROLE",
            targetId = role.id,
            summary = "Deleted custom role \"${role.name}\""
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Organisation Media ---

    suspend fun addOrgMedia(
        org: OrganizationDoc,
        title: String,
        description: String,
        mediaType: String,
        category: String,
        url: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(url.startsWith("https://")) { "Enter a valid HTTPS media URL." }
        db.collection("organisationMedia").document().set(
            mapOf(
                "organizationId" to org.id,
                "ownerUid" to org.ownerId,
                "title" to title.trim().take(120),
                "description" to description.trim().take(400),
                "mediaType" to mediaType,
                "category" to category,
                "url" to url.trim().take(600),
                "visibility" to "PUBLIC",
                "uploadedByUid" to uid,
                "uploadedByName" to actorName(),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
