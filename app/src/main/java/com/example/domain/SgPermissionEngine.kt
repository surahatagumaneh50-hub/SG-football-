package com.example.domain

import com.example.data.model.PlatformPermissions
import com.example.data.model.PublisherPermissions
import com.example.data.model.SystemPlatformRoles

/**
 * Scope boundaries for every permission evaluation in SG Football.
 * Ensures a manager of Team A, Tournament A, or Organisation A can NEVER gain
 * implicit access to Team B, Tournament B, or Organisation B.
 */
enum class PermissionScope {
    PLATFORM,
    ORGANISATION,
    TEAM,
    TOURNAMENT,
    MATCH,
    CONTENT
}

/**
 * Immutable snapshot of an authenticated user's roles, permissions, and scoped memberships.
 * Always mirrored on the backend by `firestore.rules` — UI hiding is convenience only.
 */
data class PermissionContext(
    val userId: String = "",
    val email: String = "",
    val isEmailVerified: Boolean = false,
    val isSuperAdmin: Boolean = false,
    val platformRoleIds: Set<String> = emptySet(),
    val platformPermissions: Set<String> = emptySet(),
    val ownedOrgIds: Set<String> = emptySet(),
    val orgMemberships: Map<String, ScopedMembership> = emptyMap(),
    val ownedTeamIds: Set<String> = emptySet(),
    val teamMemberships: Map<String, ScopedMembership> = emptyMap(),
    val ownedTournamentIds: Set<String> = emptySet(),
    val tournamentMemberships: Map<String, ScopedMembership> = emptyMap(),
    val matchOperatorMatchIds: Set<String> = emptySet()
) {
    val isAuthenticated: Boolean get() = userId.isNotBlank()
}

data class ScopedMembership(
    val resourceId: String,
    val roleId: String,
    val status: String = "ACTIVE",
    val permissions: Set<String> = emptySet()
) {
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
}

/**
 * ONE central, reusable permission engine shared across Android ViewModels,
 * repositories, navigation gates, and unit tests.
 *
 * Strictly enforces:
 *  - Separate Platform, Organisation, Team, Tournament, Match, and Content scopes.
 *  - Publishers NEVER gain team ownership or tournament administration rights.
 *  - Scoped team/org/tournament managers only access explicitly assigned resource IDs.
 *  - Super Admin retains full governance while preventing self-lockout / self-promotion in repositories.
 */
object SgPermissionEngine {

    private val platformAdminElevated = setOf(
        SystemPlatformRoles.SUPER_ADMIN,
        SystemPlatformRoles.PLATFORM_ADMIN
    )

    fun hasRole(
        ctx: PermissionContext,
        roleId: String,
        scope: PermissionScope = PermissionScope.PLATFORM,
        resourceId: String = ""
    ): Boolean {
        if (!ctx.isAuthenticated || roleId.isBlank()) return false
        val targetRole = roleId.trim().uppercase()
        return when (scope) {
            PermissionScope.PLATFORM ->
                (targetRole == SystemPlatformRoles.SUPER_ADMIN && ctx.isSuperAdmin) ||
                    ctx.platformRoleIds.any { it.equals(targetRole, ignoreCase = true) }

            PermissionScope.ORGANISATION -> {
                if (resourceId.isBlank()) return false
                if (targetRole == "ORG_OWNER" && resourceId in ctx.ownedOrgIds) return true
                val mem = ctx.orgMemberships[resourceId]
                mem != null && mem.isActive && mem.roleId.equals(targetRole, ignoreCase = true)
            }

            PermissionScope.TEAM -> {
                if (resourceId.isBlank()) return false
                if (targetRole == "TEAM_OWNER" && resourceId in ctx.ownedTeamIds) return true
                val mem = ctx.teamMemberships[resourceId]
                mem != null && mem.isActive && mem.roleId.equals(targetRole, ignoreCase = true)
            }

            PermissionScope.TOURNAMENT -> {
                if (resourceId.isBlank()) return false
                if (targetRole == "TOURNAMENT_OWNER" && resourceId in ctx.ownedTournamentIds) return true
                val mem = ctx.tournamentMemberships[resourceId]
                mem != null && mem.isActive && mem.roleId.equals(targetRole, ignoreCase = true)
            }

            PermissionScope.MATCH -> {
                if (resourceId.isBlank()) return false
                targetRole == "MATCH_OPERATOR" && resourceId in ctx.matchOperatorMatchIds
            }

            PermissionScope.CONTENT ->
                ctx.platformRoleIds.any { it.equals(targetRole, ignoreCase = true) }
        }
    }

    fun hasPermission(
        ctx: PermissionContext,
        permission: String,
        scope: PermissionScope = PermissionScope.PLATFORM,
        resourceId: String = ""
    ): Boolean {
        if (!ctx.isAuthenticated || permission.isBlank()) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true

        return when (scope) {
            PermissionScope.PLATFORM ->
                permission in ctx.platformPermissions

            PermissionScope.ORGANISATION ->
                canManageOrganisation(ctx, resourceId, permission)

            PermissionScope.TEAM ->
                canManageTeam(ctx, resourceId, ownerUid = "", requiredPermission = permission)

            PermissionScope.TOURNAMENT ->
                canManageTournament(ctx, resourceId, ownerUid = "", requiredPermission = permission)

            PermissionScope.MATCH ->
                canOperateMatch(ctx, tournamentId = "", matchId = resourceId, ownerUid = "")

            PermissionScope.CONTENT ->
                canPublishContent(ctx, authorUid = "", requiredPermission = permission)
        }
    }

    fun canManagePlatform(
        ctx: PermissionContext,
        requiredPermission: String = ""
    ): Boolean {
        if (!ctx.isAuthenticated) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true
        if (requiredPermission.isBlank()) {
            return ctx.platformRoleIds.any { it in platformAdminElevated } ||
                ctx.platformPermissions.isNotEmpty()
        }
        return requiredPermission in ctx.platformPermissions
    }

    fun canAccessOrganisation(
        ctx: PermissionContext,
        organisationId: String
    ): Boolean {
        if (!ctx.isAuthenticated || organisationId.isBlank()) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true
        if (PlatformPermissions.MANAGE_ORGANIZATIONS in ctx.platformPermissions) return true
        if (organisationId in ctx.ownedOrgIds) return true
        return ctx.orgMemberships[organisationId]?.isActive == true
    }

    fun canManageOrganisation(
        ctx: PermissionContext,
        organisationId: String,
        requiredPermission: String = ""
    ): Boolean {
        if (!ctx.isAuthenticated || organisationId.isBlank()) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true
        if (PlatformPermissions.MANAGE_ORGANIZATIONS in ctx.platformPermissions) return true
        if (organisationId in ctx.ownedOrgIds) return true
        val mem = ctx.orgMemberships[organisationId] ?: return false
        if (!mem.isActive) return false
        if (mem.roleId.equals("ORG_OWNER", ignoreCase = true) ||
            mem.roleId.equals("ORG_ADMIN", ignoreCase = true) ||
            mem.roleId.equals("ORGANISATION_ADMIN", ignoreCase = true)
        ) {
            return true
        }
        if (requiredPermission.isBlank()) return false
        return requiredPermission in mem.permissions
    }

    fun canManageTeam(
        ctx: PermissionContext,
        teamId: String,
        ownerUid: String = "",
        requiredPermission: String = ""
    ): Boolean {
        if (!ctx.isAuthenticated || teamId.isBlank()) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true
        if (PlatformPermissions.MANAGE_TEAMS in ctx.platformPermissions) return true
        // Owner match (either explicit ownerUid or preloaded ownedTeamIds)
        if ((ownerUid.isNotBlank() && ownerUid == ctx.userId) || teamId in ctx.ownedTeamIds) return true
        val mem = ctx.teamMemberships[teamId] ?: return false
        if (!mem.isActive) return false
        val role = mem.roleId.uppercase()
        if (role == "TEAM_OWNER" || role == "TEAM_ADMIN" || role == "TEAM_ADMINISTRATOR") return true
        if (role == "TEAM_VIEWER") return false
        if (requiredPermission.isBlank()) {
            return role == "TEAM_MANAGER" || mem.permissions.isNotEmpty()
        }
        return requiredPermission in mem.permissions
    }

    fun canManageTournament(
        ctx: PermissionContext,
        tournamentId: String,
        ownerUid: String = "",
        requiredPermission: String = ""
    ): Boolean {
        if (!ctx.isAuthenticated || tournamentId.isBlank()) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true
        if (PlatformPermissions.MANAGE_TOURNAMENTS in ctx.platformPermissions) return true
        if ((ownerUid.isNotBlank() && ownerUid == ctx.userId) || tournamentId in ctx.ownedTournamentIds) return true
        val mem = ctx.tournamentMemberships[tournamentId] ?: return false
        if (!mem.isActive) return false
        val role = mem.roleId.uppercase()
        if (role == "TOURNAMENT_OWNER" || role == "TOURNAMENT_ADMIN" || role == "TOURNAMENT_ADMINISTRATOR") return true
        if (role == "VIEWER") return false
        if (requiredPermission.isBlank()) {
            return role == "TOURNAMENT_MANAGER" || role == "COMPETITION_MANAGER" || mem.permissions.isNotEmpty()
        }
        return requiredPermission in mem.permissions
    }

    fun canOperateMatch(
        ctx: PermissionContext,
        tournamentId: String,
        matchId: String,
        ownerUid: String = ""
    ): Boolean {
        if (!ctx.isAuthenticated) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true
        if (PlatformPermissions.LIVE_CONTROL in ctx.platformPermissions ||
            PlatformPermissions.MANAGE_MATCHES in ctx.platformPermissions
        ) return true
        if (matchId.isNotBlank() && matchId in ctx.matchOperatorMatchIds) return true
        if (tournamentId.isNotBlank()) {
            if ((ownerUid.isNotBlank() && ownerUid == ctx.userId) || tournamentId in ctx.ownedTournamentIds) return true
            val mem = ctx.tournamentMemberships[tournamentId]
            if (mem != null && mem.isActive) {
                val role = mem.roleId.uppercase()
                if (role in setOf("TOURNAMENT_OWNER", "TOURNAMENT_ADMIN", "TOURNAMENT_MANAGER", "MATCH_OPERATOR", "REFEREE")) {
                    return true
                }
                if ("LIVE_CONTROL" in mem.permissions || "MANAGE_MATCHES" in mem.permissions) {
                    return true
                }
            }
        }
        return false
    }

    fun canPublishContent(
        ctx: PermissionContext,
        authorUid: String = "",
        requiredPermission: String = PublisherPermissions.CREATE_NEWS
    ): Boolean {
        if (!ctx.isAuthenticated) return false
        if (ctx.isSuperAdmin || PlatformPermissions.ALL in ctx.platformPermissions) return true
        if (PlatformPermissions.MANAGE_CONTENT in ctx.platformPermissions ||
            PlatformPermissions.MANAGE_NEWS in ctx.platformPermissions
        ) return true
        val hasPerm = requiredPermission in ctx.platformPermissions
        if (!hasPerm) return false
        // Edit/delete-own permissions must match the authenticated author
        return if (requiredPermission == PublisherPermissions.EDIT_OWN_NEWS ||
            requiredPermission == PublisherPermissions.DELETE_OWN_DRAFTS
        ) {
            authorUid.isBlank() || authorUid == ctx.userId
        } else {
            true
        }
    }
}
