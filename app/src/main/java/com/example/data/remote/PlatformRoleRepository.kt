package com.example.data.remote

import com.example.data.model.PLATFORM_OWNER_EMAIL
import com.example.data.model.PlatformAdminRole
import com.example.data.model.PlatformPermissions
import com.example.data.model.PlatformRoleAssignmentDoc
import com.example.data.model.PlatformRoleDoc
import com.example.data.model.SystemPlatformRoles
import com.example.data.model.UserProfileDoc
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

/**
 * Trusted repository for Platform Roles (`platformRoles`) and Role Assignments (`platformRoleAssignments`).
 * Platform roles remain strictly separate from organization-level and tournament-level roles.
 */
class PlatformRoleRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Administrator sign-in required.")

    private fun actorName(): String =
        auth.currentUser?.displayName?.trim()?.ifBlank { "Super Admin" }?.take(80) ?: "Super Admin"

    private fun actorEmail(): String =
        auth.currentUser?.email?.trim()?.take(160) ?: ""

    private fun isOwnerEmailSession(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(PLATFORM_OWNER_EMAIL, ignoreCase = true)
    }

    private fun <T> Flow<T>.wrapErrors(operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            handleFirestoreError(fs ?: error as Exception, operation, path)
            throw error
        }

    fun observePlatformRoles(): Flow<List<PlatformRoleDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("platformRoles").snapshots()
                .map { snap ->
                    val docs = snap.toObjects(PlatformRoleDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    SystemPlatformRoles.mergeRolesWithDefaults(docs)
                }
                .wrapErrors(OperationType.LIST, "platformRoles")
        )
    }

    fun observeRoleAssignments(): Flow<List<PlatformRoleAssignmentDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("platformRoleAssignments").snapshots()
                .map { snap ->
                    snap.toObjects(PlatformRoleAssignmentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.assignedAt?.seconds ?: 0L }
                }
                .wrapErrors(OperationType.LIST, "platformRoleAssignments")
        )
    }

    suspend fun fetchMyActiveAssignments(): List<PlatformRoleAssignmentDoc> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        return try {
            val snap = db.collection("platformRoleAssignments")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            snap.toObjects(PlatformRoleAssignmentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.isActive }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Seeds any missing predefined system roles into `platformRoles` without overwriting existing records. */
    suspend fun ensureSystemRolesSeeded(): Result<Unit> {
        return try {
            requireUid()
            val col = db.collection("platformRoles")
            val existingSnap = col.get().await()
            val existingIds = existingSnap.documents.map { it.id }.toSet()
            val missing = SystemPlatformRoles.all.filter { it.roleId !in existingIds }
            if (missing.isEmpty()) return Result.success(Unit)

            val batch = db.batch()
            missing.forEach { role ->
                batch.set(
                    col.document(role.roleId),
                    mapOf(
                        "roleId" to role.roleId,
                        "roleName" to role.roleName,
                        "description" to role.description,
                        "permissions" to role.permissions,
                        "isSystemRole" to true,
                        "badgeColorHex" to role.badgeColorHex,
                        "readOnly" to role.readOnly,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platformRoles")
            Result.failure(e)
        }
    }

    /**
     * Assigns one or multiple platform roles to an existing user without creating a new account.
     * Uses deterministic IDs (`{userId}__{roleId}`) to prevent duplicates and syncs `adminProfiles`
     * with the highest-priority role and union of permissions for backend rule enforcement.
     */
    suspend fun assignRolesToUser(
        targetUser: UserProfileDoc,
        selectedRoles: List<PlatformRoleDoc>,
        allAssignments: List<PlatformRoleAssignmentDoc>,
        allRoles: List<PlatformRoleDoc>,
        actorIsSuperAdmin: Boolean,
        reason: String
    ): Result<Int> {
        val targetUid = targetUser.userId.ifBlank { targetUser.id }.trim()
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Invalid target user ID."))
        if (selectedRoles.isEmpty()) return Result.failure(IllegalArgumentException("Select at least one role."))

        return try {
            val actorUid = requireUid()
            if (!actorIsSuperAdmin) {
                return Result.failure(SecurityException("Only Super Admins can assign protected platform roles."))
            }
            if (targetUid == actorUid) {
                return Result.failure(SecurityException("You cannot modify your own platform roles."))
            }

            val existingForUser = allAssignments.filter { it.userId == targetUid }
            val activeRoleIdsBefore = existingForUser.filter { it.isActive }.map { it.roleId }.toSet()
            val toAssign = selectedRoles.distinctBy { it.effectiveId }
                .filter { it.effectiveId !in activeRoleIdsBefore }

            if (toAssign.isEmpty()) {
                return Result.failure(IllegalStateException("Selected role(s) are already assigned to this user."))
            }

            val batch = db.batch()
            val assignCol = db.collection("platformRoleAssignments")
            val targetName = targetUser.fullName.ifBlank { targetUser.displayName }.ifBlank { "SG User" }.take(80)
            val targetEmail = targetUser.email.trim().take(160)

            toAssign.forEach { role ->
                val docId = SystemPlatformRoles.deterministicAssignmentId(targetUid, role.effectiveId)
                val ref = assignCol.document(docId)
                val prevDoc = existingForUser.firstOrNull { it.effectiveId == docId || it.roleId == role.effectiveId }
                val payload = mutableMapOf<String, Any>(
                    "assignmentId" to docId,
                    "userId" to targetUid,
                    "userDisplayName" to targetName,
                    "userEmail" to targetEmail,
                    "roleId" to role.effectiveId,
                    "roleName" to role.roleName.take(80),
                    "assignedBy" to actorUid,
                    "assignedByName" to actorName(),
                    "status" to "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (prevDoc == null) {
                    payload["assignedAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, payload)
                } else {
                    batch.update(ref, payload)
                }
            }

            val newActiveRoleIds = (activeRoleIdsBefore + toAssign.map { it.effectiveId }).toSet()
            syncAdminProfileInBatch(batch, targetUid, targetEmail, targetName, newActiveRoleIds, allRoles, reason)
            batch.commit().await()

            val prevLabel = activeRoleIdsBefore.sorted().joinToString(", ").ifBlank { "None" }
            val newLabel = newActiveRoleIds.sorted().joinToString(", ")
            writeAudit(
                action = "PLATFORM_ROLE_ASSIGNED",
                entityType = "ROLE_ASSIGNMENT",
                entityId = targetUid,
                previousValue = "User=$targetEmail | Roles=[$prevLabel]",
                newValue = "User=$targetEmail | Roles=[$newLabel] (+${toAssign.joinToString { it.roleName }})",
                reason = reason.ifBlank { "Assigned via Users & Roles" }
            )
            Result.success(toAssign.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platformRoleAssignments")
            Result.failure(e)
        }
    }

    /**
     * Replaces a user's entire set of active platform roles atomically (Change Role workflow).
     * Prevents removing the last active Super Admin or self-modification.
     */
    suspend fun replaceUserRoles(
        targetUser: UserProfileDoc,
        desiredRoles: List<PlatformRoleDoc>,
        allAssignments: List<PlatformRoleAssignmentDoc>,
        allRoles: List<PlatformRoleDoc>,
        actorIsSuperAdmin: Boolean,
        reason: String
    ): Result<Unit> {
        val targetUid = targetUser.userId.ifBlank { targetUser.id }.trim()
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Invalid target user ID."))

        return try {
            val actorUid = requireUid()
            if (!actorIsSuperAdmin) {
                return Result.failure(SecurityException("Only Super Admins can change platform roles."))
            }
            if (targetUid == actorUid) {
                return Result.failure(SecurityException("You cannot modify your own platform roles."))
            }

            val existingForUser = allAssignments.filter { it.userId == targetUid }
            val activeBefore = existingForUser.filter { it.isActive }.map { it.roleId }.toSet()
            val desiredIds = desiredRoles.map { it.effectiveId }.toSet()

            // Protect primary owner & last active Super Admin
            if (SystemPlatformRoles.SUPER_ADMIN in activeBefore && SystemPlatformRoles.SUPER_ADMIN !in desiredIds) {
                if (targetUser.email.equals(PLATFORM_OWNER_EMAIL, ignoreCase = true)) {
                    return Result.failure(SecurityException("The primary platform owner's Super Admin role cannot be removed."))
                }
                val otherActiveSupers = allAssignments.count {
                    it.roleId == SystemPlatformRoles.SUPER_ADMIN && it.isActive && it.userId != targetUid
                }
                if (otherActiveSupers < 1 && !isOwnerEmailSession()) {
                    return Result.failure(SecurityException("Cannot remove the last active Super Admin."))
                }
            }

            val batch = db.batch()
            val assignCol = db.collection("platformRoleAssignments")
            val targetName = targetUser.fullName.ifBlank { targetUser.displayName }.ifBlank { "SG User" }.take(80)
            val targetEmail = targetUser.email.trim().take(160)

            // Add / reactivate desired roles
            desiredRoles.distinctBy { it.effectiveId }.forEach { role ->
                val docId = SystemPlatformRoles.deterministicAssignmentId(targetUid, role.effectiveId)
                val ref = assignCol.document(docId)
                val prevDoc = existingForUser.firstOrNull { it.effectiveId == docId || it.roleId == role.effectiveId }
                val payload = mutableMapOf<String, Any>(
                    "assignmentId" to docId,
                    "userId" to targetUid,
                    "userDisplayName" to targetName,
                    "userEmail" to targetEmail,
                    "roleId" to role.effectiveId,
                    "roleName" to role.roleName.take(80),
                    "assignedBy" to actorUid,
                    "assignedByName" to actorName(),
                    "status" to "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (prevDoc == null) {
                    payload["assignedAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, payload)
                } else if (!prevDoc.isActive) {
                    batch.update(ref, payload)
                }
            }

            // Mark removed roles as REMOVED (preserving history)
            existingForUser.filter { it.isActive && it.roleId !in desiredIds }.forEach { oldAssign ->
                batch.update(
                    assignCol.document(oldAssign.effectiveId),
                    mapOf(
                        "status" to "REMOVED",
                        "assignedBy" to actorUid,
                        "assignedByName" to actorName(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            syncAdminProfileInBatch(batch, targetUid, targetEmail, targetName, desiredIds, allRoles, reason)
            batch.commit().await()

            writeAudit(
                action = "PLATFORM_ROLE_CHANGED",
                entityType = "ROLE_ASSIGNMENT",
                entityId = targetUid,
                previousValue = "User=$targetEmail | Roles=[${activeBefore.sorted().joinToString(", ").ifBlank { "None" }}]",
                newValue = "User=$targetEmail | Roles=[${desiredIds.sorted().joinToString(", ").ifBlank { "None" }}]",
                reason = reason.ifBlank { "Updated via Users & Roles" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "platformRoleAssignments")
            Result.failure(e)
        }
    }

    /** Removes a single assigned platform role while protecting the last active Super Admin. */
    suspend fun removeRoleFromUser(
        targetUser: UserProfileDoc,
        assignment: PlatformRoleAssignmentDoc,
        allAssignments: List<PlatformRoleAssignmentDoc>,
        allRoles: List<PlatformRoleDoc>,
        actorIsSuperAdmin: Boolean,
        reason: String
    ): Result<Unit> {
        val targetUid = targetUser.userId.ifBlank { targetUser.id }.ifBlank { assignment.userId }.trim()
        return try {
            val actorUid = requireUid()
            if (!actorIsSuperAdmin) {
                return Result.failure(SecurityException("Only Super Admins can remove platform roles."))
            }
            if (targetUid == actorUid) {
                return Result.failure(SecurityException("You cannot remove your own platform roles."))
            }
            if (assignment.roleId == SystemPlatformRoles.SUPER_ADMIN) {
                if (targetUser.email.equals(PLATFORM_OWNER_EMAIL, ignoreCase = true) ||
                    assignment.userEmail.equals(PLATFORM_OWNER_EMAIL, ignoreCase = true)
                ) {
                    return Result.failure(SecurityException("The primary platform owner's Super Admin role cannot be removed."))
                }
                val otherActiveSupers = allAssignments.count {
                    it.roleId == SystemPlatformRoles.SUPER_ADMIN && it.isActive && it.userId != targetUid
                }
                if (otherActiveSupers < 1 && !isOwnerEmailSession()) {
                    return Result.failure(SecurityException("Cannot remove the last active Super Admin."))
                }
            }

            val remainingActive = allAssignments
                .filter { it.userId == targetUid && it.isActive && it.effectiveId != assignment.effectiveId }
                .map { it.roleId }
                .toSet()

            val batch = db.batch()
            batch.update(
                db.collection("platformRoleAssignments").document(assignment.effectiveId),
                mapOf(
                    "status" to "REMOVED",
                    "assignedBy" to actorUid,
                    "assignedByName" to actorName(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val targetName = targetUser.fullName.ifBlank { targetUser.displayName }.ifBlank { assignment.userDisplayName }.ifBlank { "SG User" }.take(80)
            val targetEmail = targetUser.email.ifBlank { assignment.userEmail }.trim().take(160)
            syncAdminProfileInBatch(batch, targetUid, targetEmail, targetName, remainingActive, allRoles, reason)
            batch.commit().await()

            writeAudit(
                action = "PLATFORM_ROLE_REMOVED",
                entityType = "ROLE_ASSIGNMENT",
                entityId = targetUid,
                previousValue = "User=$targetEmail | Removed=${assignment.roleName}",
                newValue = "User=$targetEmail | Remaining=[${remainingActive.sorted().joinToString(", ").ifBlank { "None" }}]",
                reason = reason.ifBlank { "Removed via Users & Roles" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "platformRoleAssignments/${assignment.effectiveId}")
            Result.failure(e)
        }
    }

    /** Creates a custom platform role with granular permissions. */
    suspend fun createCustomRole(
        roleName: String,
        description: String,
        permissions: List<String>,
        badgeColorHex: String,
        readOnly: Boolean
    ): Result<String> {
        val cleanName = roleName.trim()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter a role name (at least 2 characters)."))
        if (permissions.isEmpty()) return Result.failure(IllegalArgumentException("Select at least one permission."))

        val roleId = SystemPlatformRoles.sanitizeRoleId(cleanName)
        return try {
            requireUid()
            val ref = db.collection("platformRoles").document(roleId)
            val snap = ref.get().await()
            if (snap.exists()) {
                return Result.failure(IllegalStateException("A role with ID '$roleId' already exists."))
            }
            ref.set(
                mapOf(
                    "roleId" to roleId,
                    "roleName" to cleanName.take(60),
                    "description" to description.trim().take(400),
                    "permissions" to permissions.distinct().take(40),
                    "isSystemRole" to false,
                    "badgeColorHex" to badgeColorHex.trim().ifBlank { "#00A8FF" }.take(12),
                    "readOnly" to readOnly,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit(
                action = "CUSTOM_ROLE_CREATED",
                entityType = "PLATFORM_ROLE",
                entityId = roleId,
                previousValue = "none",
                newValue = "$cleanName (${permissions.size} permissions)",
                reason = "Created custom platform role"
            )
            Result.success(roleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "platformRoles/$roleId")
            Result.failure(e)
        }
    }

    /** Updates an existing platform role's description, permissions, and color. */
    suspend fun updateRole(
        existing: PlatformRoleDoc,
        roleName: String,
        description: String,
        permissions: List<String>,
        badgeColorHex: String,
        readOnly: Boolean
    ): Result<Unit> {
        val roleId = existing.effectiveId
        if (permissions.isEmpty()) return Result.failure(IllegalArgumentException("Select at least one permission."))
        return try {
            requireUid()
            val ref = db.collection("platformRoles").document(roleId)
            val snap = ref.get().await()
            val effectivePermissions = if (roleId == SystemPlatformRoles.SUPER_ADMIN) {
                (permissions + PlatformPermissions.ALL).distinct()
            } else {
                permissions.distinct().take(40)
            }
            val payload = mutableMapOf<String, Any>(
                "roleId" to roleId,
                "roleName" to roleName.trim().ifBlank { existing.roleName }.take(60),
                "description" to description.trim().take(400),
                "permissions" to effectivePermissions,
                "isSystemRole" to existing.isSystemRole,
                "badgeColorHex" to badgeColorHex.trim().ifBlank { existing.badgeColorHex }.take(12),
                "readOnly" to readOnly,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            writeAudit(
                action = "PLATFORM_ROLE_UPDATED",
                entityType = "PLATFORM_ROLE",
                entityId = roleId,
                previousValue = "${existing.roleName} (${existing.permissions.size} perms)",
                newValue = "$roleName (${effectivePermissions.size} perms)",
                reason = "Updated platform role definition"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "platformRoles/$roleId")
            Result.failure(e)
        }
    }

    /** Deletes a custom platform role only when no users are actively assigned to it. */
    suspend fun deleteCustomRole(
        role: PlatformRoleDoc,
        allAssignments: List<PlatformRoleAssignmentDoc>
    ): Result<Unit> {
        if (role.isSystemRole) return Result.failure(SecurityException("System platform roles cannot be deleted."))
        val activeCount = allAssignments.count { it.roleId == role.effectiveId && it.isActive }
        if (activeCount > 0) {
            return Result.failure(IllegalStateException("Remove this role from all $activeCount assigned user(s) before deleting."))
        }
        return try {
            requireUid()
            db.collection("platformRoles").document(role.effectiveId).delete().await()
            writeAudit(
                action = "CUSTOM_ROLE_DELETED",
                entityType = "PLATFORM_ROLE",
                entityId = role.effectiveId,
                previousValue = role.roleName,
                newValue = "DELETED",
                reason = "Deleted unused custom platform role"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "platformRoles/${role.effectiveId}")
            Result.failure(e)
        }
    }

    suspend fun suspendOrReactivateUser(
        targetUser: UserProfileDoc,
        newStatus: String,
        reason: String
    ): Result<Unit> {
        val targetUid = targetUser.userId.ifBlank { targetUser.id }
        return try {
            val actorUid = requireUid()
            if (targetUid == actorUid && newStatus == "SUSPENDED") {
                return Result.failure(SecurityException("You cannot suspend your own account."))
            }
            if (targetUser.email.equals(PLATFORM_OWNER_EMAIL, ignoreCase = true) && newStatus == "SUSPENDED") {
                return Result.failure(SecurityException("The primary platform owner account cannot be suspended."))
            }
            val prevStatus = targetUser.accountStatus.ifBlank { targetUser.status }
            db.collection("users").document(targetUid)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "accountStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            writeAudit(
                action = if (newStatus == "SUSPENDED") "USER_SUSPENDED" else "USER_REACTIVATED",
                entityType = "USER",
                entityId = targetUid,
                previousValue = "User=${targetUser.email} | Status=$prevStatus",
                newValue = "User=${targetUser.email} | Status=$newStatus",
                reason = reason.ifBlank { "Account status updated by admin" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    private suspend fun syncAdminProfileInBatch(
        batch: com.google.firebase.firestore.WriteBatch,
        targetUid: String,
        targetEmail: String,
        targetName: String,
        activeRoleIds: Set<String>,
        allRoles: List<PlatformRoleDoc>,
        notes: String
    ) {
        val adminRef = db.collection("adminProfiles").document(targetUid)
        val snap = adminRef.get().await()
        if (activeRoleIds.isEmpty()) {
            if (snap.exists()) {
                batch.update(
                    adminRef,
                    mapOf(
                        "status" to "SUSPENDED",
                        "permissions" to emptyList<String>(),
                        "notes" to notes.trim().ifBlank { "All platform roles removed" }.take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            return
        }

        val topRoleId = SystemPlatformRoles.highestPriorityRoleId(activeRoleIds) ?: activeRoleIds.first()
        val legacyRole = SystemPlatformRoles.toLegacyAdminRole(topRoleId)
        val mergedPermissions = activeRoleIds.flatMap { rid ->
            allRoles.firstOrNull { it.effectiveId == rid }?.permissions
                ?: SystemPlatformRoles.all.firstOrNull { it.roleId == rid }?.permissions
                ?: emptyList()
        }.distinct().take(40)

        val payload = mutableMapOf<String, Any>(
            "uid" to targetUid,
            "email" to targetEmail.take(160),
            "displayName" to targetName.take(80),
            "role" to legacyRole.name,
            "status" to "ACTIVE",
            "assignedTournamentIds" to (snap.get("assignedTournamentIds") as? List<*> ?: emptyList<String>()).filterIsInstance<String>().take(50),
            "permissions" to mergedPermissions.ifEmpty { legacyRole.defaultPermissions },
            "notes" to notes.trim().ifBlank { "Synced from platformRoleAssignments: ${activeRoleIds.sorted().joinToString(", ")}" }.take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!snap.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            batch.set(adminRef, payload)
        } else {
            payload.remove("uid")
            batch.update(adminRef, payload)
        }
    }

    private suspend fun writeAudit(
        action: String,
        entityType: String,
        entityId: String,
        previousValue: String,
        newValue: String,
        reason: String
    ) {
        try {
            val user = auth.currentUser ?: return
            db.collection("platformAuditLogs").document().set(
                mapOf(
                    "actorUid" to user.uid,
                    "actorEmail" to actorEmail(),
                    "actorName" to actorName(),
                    "action" to action.take(80),
                    "entityType" to entityType.take(40),
                    "entityId" to entityId.take(128),
                    "previousValue" to previousValue.take(500),
                    "newValue" to newValue.take(500),
                    "reason" to reason.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Audit log write failure should never crash main transaction
        }
    }
}
