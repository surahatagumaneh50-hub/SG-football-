package com.example.data.remote

import com.example.data.model.CreatorProfileDoc
import com.example.data.model.OrganizationCustomRoleDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.OrganizationInvitationDoc
import com.example.data.model.OrganizationMemberDoc
import com.example.data.model.OrganizationMemberRole
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.util.UUID

/**
 * Manages SG Football Tournament Creator accounts, multi-organization workspaces,
 * member roles, custom roles, expiring invitations, and public organization pages.
 */
class CreatorOrgRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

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

    fun observeMyCreatorProfile(userId: String): Flow<CreatorProfileDoc?> = flow {
        val uid = requireUserId()
        if (uid != userId) { emit(null); return@flow }
        emitAll(
            db.collection("creatorProfiles").document(userId)
                .snapshots()
                .map { it.toObject(CreatorProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFs(uid, OperationType.GET, "creatorProfiles/$userId")
        )
    }

    fun observeMyOrganizations(userId: String): Flow<List<OrganizationDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("organizations")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrganizationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "organizations")
        )
    }

    fun observePublicOrganizations(): Flow<List<OrganizationDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("organizations")
                .whereEqualTo("publicProfileEnabled", true)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrganizationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followerCount }
                }
                .logFs(uid, OperationType.LIST, "organizations")
        )
    }

    fun observeAllOrganizationsForAdmin(): Flow<List<OrganizationDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("organizations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrganizationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "organizations")
        )
    }

    fun observeAllCreatorsForAdmin(): Flow<List<CreatorProfileDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("creatorProfiles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CreatorProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "creatorProfiles")
        )
    }

    fun observeOrgMembers(orgId: String): Flow<List<OrganizationMemberDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("organizationMembers")
                .whereEqualTo("organizationId", orgId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrganizationMemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.role != OrganizationMemberRole.ORG_OWNER.name }
                }
                .logFs(uid, OperationType.LIST, "organizationMembers")
        )
    }

    fun observeOrgInvitations(orgId: String): Flow<List<OrganizationInvitationDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("organizationInvitations")
                .whereEqualTo("organizationId", orgId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrganizationInvitationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "organizationInvitations")
        )
    }

    fun observeMyIncomingInvitations(userEmail: String): Flow<List<OrganizationInvitationDoc>> = flow {
        val uid = requireUserId()
        val email = userEmail.trim().lowercase()
        if (email.isBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("organizationInvitations")
                .whereEqualTo("inviteeEmail", email)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrganizationInvitationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "PENDING" }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFs(uid, OperationType.LIST, "organizationInvitations")
        )
    }

    fun observeCustomRoles(orgId: String): Flow<List<OrganizationCustomRoleDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("organizationRoles")
                .whereEqualTo("organizationId", orgId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrganizationCustomRoleDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFs(uid, OperationType.LIST, "organizationRoles")
        )
    }

    /**
     * Atomically upgrades an existing authenticated user into a Tournament Creator
     * WITHOUT creating a second auth account, registers their organization, and records
     * their ORG_OWNER membership.
     */
    suspend fun registerCreatorAndOrganization(
        fullName: String,
        creatorUsername: String,
        phone: String,
        country: String,
        city: String,
        orgName: String,
        orgUsername: String,
        orgType: String,
        logoUrl: String,
        coverImageUrl: String,
        orgEmail: String,
        contactPhone: String,
        website: String,
        description: String,
        federation: String,
        socialLinks: String,
        publicProfileEnabled: Boolean,
        showContactPublicly: Boolean,
        defaultVisibility: String,
        defaultLanguage: String,
        notifyGoals: Boolean,
        notifyMatches: Boolean,
        notifyInvites: Boolean,
        acceptedTerms: Boolean
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(acceptedTerms) { "Please accept the Tournament Creator & Organization rules." }
            val cleanFull = fullName.trim()
            val cleanOrg = orgName.trim()
            require(cleanFull.length in 2..80) { "Full name must be 2–80 characters." }
            require(cleanOrg.length in 2..100) { "Organization name must be 2–100 characters." }

            val safeCreatorUser = creatorUsername.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "").ifBlank {
                cleanFull.lowercase().replace(Regex("[^a-z0-9]"), "").take(20).ifBlank { "creator" }
            }.take(40)
            val safeOrgSlug = orgUsername.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "").ifBlank {
                cleanOrg.lowercase().replace(Regex("[^a-z0-9-]"), "-").trim('-').take(30).ifBlank { "org-${uid.take(6)}" }
            }.take(50)

            val orgRef = db.collection("organizations").document()
            val creatorRef = db.collection("creatorProfiles").document(uid)
            val memberRef = db.collection("organizationMembers").document("${orgRef.id}_${uid}")
            val userEmail = auth.currentUser?.email ?: orgEmail.trim()

            val batch = db.batch()
            batch.set(
                orgRef,
                mapOf(
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "name" to cleanOrg,
                    "username" to safeOrgSlug,
                    "orgType" to orgType.take(60),
                    "logoUrl" to logoUrl.trim().take(500),
                    "coverImageUrl" to coverImageUrl.trim().take(500),
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(80),
                    "orgEmail" to orgEmail.trim().ifBlank { userEmail }.take(160),
                    "contactPhone" to contactPhone.trim().take(40),
                    "website" to website.trim().take(240),
                    "description" to description.trim().take(1000),
                    "federation" to federation.trim().take(120),
                    "socialLinks" to socialLinks.trim().take(400),
                    "publicProfileEnabled" to publicProfileEnabled,
                    "showContactPublicly" to showContactPublicly,
                    "defaultVisibility" to if (defaultVisibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                    "defaultLanguage" to defaultLanguage.ifBlank { "en" }.take(10),
                    "verificationStatus" to "UNVERIFIED",
                    "status" to "ACTIVE",
                    "followerUids" to emptyList<String>(),
                    "followerCount" to 0L,
                    "pageVisits" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                creatorRef,
                mapOf(
                    "userId" to uid,
                    "fullName" to cleanFull,
                    "username" to safeCreatorUser,
                    "email" to userEmail.take(160),
                    "photoUrl" to (auth.currentUser?.photoUrl?.toString() ?: "").take(500),
                    "phone" to phone.trim().take(40),
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(80),
                    "defaultOrganizationId" to orgRef.id,
                    "defaultLanguage" to defaultLanguage.ifBlank { "en" }.take(10),
                    "defaultVisibility" to if (defaultVisibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                    "notifyGoals" to notifyGoals,
                    "notifyMatches" to notifyMatches,
                    "notifyInvites" to notifyInvites,
                    "acceptedTerms" to true,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "organizationId" to orgRef.id,
                    "userId" to uid,
                    "displayName" to cleanFull,
                    "email" to userEmail.take(160),
                    "role" to OrganizationMemberRole.ORG_OWNER.name,
                    "customRoleName" to "",
                    "permissions" to OrganizationMemberRole.ORG_OWNER.defaultPermissions,
                    "assignedTournamentIds" to emptyList<String>(),
                    "invitationStatus" to "ACCEPTED",
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            // Upgrade the existing user's single account record to CREATOR (never creating a second account)
            try {
                db.collection("users").document(uid).update(
                    mapOf(
                        "accountType" to "CREATOR",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-fatal if user doc was not yet synced
            }
            Result.success(orgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "organizations")
            Result.failure(e)
        }
    }

    suspend fun createAdditionalOrganization(
        name: String,
        username: String,
        orgType: String,
        country: String,
        city: String,
        description: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..100) { "Organization name must be 2–100 characters." }
            val slug = username.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "").ifBlank {
                cleanName.lowercase().replace(Regex("[^a-z0-9-]"), "-").trim('-').take(30)
            }.take(50)
            val orgRef = db.collection("organizations").document()
            val memberRef = db.collection("organizationMembers").document("${orgRef.id}_${uid}")
            val userEmail = auth.currentUser?.email ?: ""
            val batch = db.batch()
            batch.set(
                orgRef,
                mapOf(
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "name" to cleanName,
                    "username" to slug,
                    "orgType" to orgType,
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(80),
                    "orgEmail" to userEmail.take(160),
                    "description" to description.trim().take(1000),
                    "publicProfileEnabled" to true,
                    "showContactPublicly" to true,
                    "defaultVisibility" to "PUBLIC",
                    "defaultLanguage" to "en",
                    "verificationStatus" to "UNVERIFIED",
                    "status" to "ACTIVE",
                    "followerUids" to emptyList<String>(),
                    "followerCount" to 0L,
                    "pageVisits" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "organizationId" to orgRef.id,
                    "userId" to uid,
                    "displayName" to (auth.currentUser?.displayName ?: "Owner").take(80),
                    "email" to userEmail.take(160),
                    "role" to OrganizationMemberRole.ORG_OWNER.name,
                    "customRoleName" to "",
                    "permissions" to OrganizationMemberRole.ORG_OWNER.defaultPermissions,
                    "assignedTournamentIds" to emptyList<String>(),
                    "invitationStatus" to "ACCEPTED",
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(orgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "organizations")
            Result.failure(e)
        }
    }

    suspend fun updateOrganizationDetails(orgId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            requireUserId()
            val safe = updates.toMutableMap().apply {
                remove("ownerId")
                remove("createdAt")
                remove("verificationStatus")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("organizations").document(orgId).update(safe).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "organizations/$orgId")
            Result.failure(e)
        }
    }

    suspend fun requestOrgVerification(orgId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("organizations").document(orgId)
                .update(mapOf("verificationStatus" to "PENDING", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFollowOrganization(org: OrganizationDoc): Result<Boolean> {
        return try {
            val uid = requireUserId()
            val currentlyFollowing = uid in org.followerUids
            val nextList = if (currentlyFollowing) org.followerUids.filterNot { it == uid } else (org.followerUids + uid).distinct()
            db.collection("organizations").document(org.id)
                .update(
                    mapOf(
                        "followerUids" to nextList,
                        "followerCount" to nextList.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(!currentlyFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendInvitation(
        org: OrganizationDoc,
        inviteeEmail: String,
        role: String,
        permissions: List<String>,
        assignedTournamentIds: List<String>,
        expiryDays: Int = 7
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanEmail = inviteeEmail.trim().lowercase()
            require(cleanEmail.contains("@") && cleanEmail.length in 5..160) { "Enter a valid invitee email address." }
            require(role != OrganizationMemberRole.ORG_OWNER.name) { "Cannot invite directly as Organization Owner." }

            val expiresAt = Timestamp(Timestamp.now().seconds + (expiryDays.coerceIn(1, 30) * 86400L), 0)
            val token = UUID.randomUUID().toString().replace("-", "").take(16)
            val ref = db.collection("organizationInvitations").document()
            ref.set(
                mapOf(
                    "organizationId" to org.id,
                    "organizationName" to org.name.take(100),
                    "inviterUid" to uid,
                    "inviterName" to (auth.currentUser?.displayName ?: "Owner").take(80),
                    "inviteeEmail" to cleanEmail,
                    "inviteeUid" to "",
                    "role" to role,
                    "permissions" to permissions,
                    "assignedTournamentIds" to assignedTournamentIds,
                    "inviteToken" to token,
                    "status" to "PENDING",
                    "expiresAt" to expiresAt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "organizationInvitations")
            Result.failure(e)
        }
    }

    suspend fun respondToInvitation(invite: OrganizationInvitationDoc, accept: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            val inviteRef = db.collection("organizationInvitations").document(invite.id)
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
                val memberRef = db.collection("organizationMembers").document("${invite.organizationId}_${uid}")
                batch.set(
                    memberRef,
                    mapOf(
                        "organizationId" to invite.organizationId,
                        "userId" to uid,
                        "displayName" to (auth.currentUser?.displayName ?: "Collaborator").take(80),
                        "email" to (auth.currentUser?.email ?: invite.inviteeEmail).take(160),
                        "role" to invite.role,
                        "customRoleName" to "",
                        "permissions" to invite.permissions,
                        "assignedTournamentIds" to invite.assignedTournamentIds,
                        "invitationStatus" to "ACCEPTED",
                        "inviteId" to invite.id,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("organizations").document(invite.organizationId),
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "lastAcceptedInviteId" to invite.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "organizationInvitations/${invite.id}")
            Result.failure(e)
        }
    }

    suspend fun createCustomRole(org: OrganizationDoc, name: String, description: String, permissions: List<String>): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..40) { "Role name must be 2–40 characters." }
            db.collection("organizationRoles").document().set(
                mapOf(
                    "organizationId" to org.id,
                    "ownerId" to uid,
                    "name" to cleanName,
                    "description" to description.trim().take(200),
                    "permissions" to permissions,
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun removeMember(orgId: String, member: OrganizationMemberDoc): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("organizationMembers").document(member.id))
            batch.update(
                db.collection("organizations").document(orgId),
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(member.userId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun transferOwnership(org: OrganizationDoc, newOwnerUid: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(org.ownerId == uid) { "Only the current Organization Owner can transfer ownership." }
            require(newOwnerUid in org.memberUids && newOwnerUid != uid) { "Select an existing organization member." }
            val batch = db.batch()
            batch.update(
                db.collection("organizations").document(org.id),
                mapOf("ownerId" to newOwnerUid, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("organizationMembers").document("${org.id}_${newOwnerUid}"),
                mapOf(
                    "role" to OrganizationMemberRole.ORG_OWNER.name,
                    "permissions" to OrganizationMemberRole.ORG_OWNER.defaultPermissions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("organizationMembers").document("${org.id}_${uid}"),
                mapOf(
                    "role" to OrganizationMemberRole.ORG_ADMIN.name,
                    "permissions" to OrganizationMemberRole.ORG_ADMIN.defaultPermissions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminSetOrganizationStatus(orgId: String, status: String, verificationStatus: String? = null): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (verificationStatus != null) updates["verificationStatus"] = verificationStatus
            db.collection("organizations").document(orgId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
