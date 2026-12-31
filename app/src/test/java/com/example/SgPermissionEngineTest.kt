package com.example

import com.example.data.model.PlatformPermissions
import com.example.data.model.PublisherPermissions
import com.example.data.model.SystemPlatformRoles
import com.example.domain.PermissionContext
import com.example.domain.PermissionScope
import com.example.domain.ScopedMembership
import com.example.domain.SgPermissionEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated role & scope isolation tests for the central SG Football permission engine.
 * Covers all 12 core platform, organisation, team, tournament, match, and viewer roles.
 */
class SgPermissionEngineTest {

    @Test
    fun unauthenticatedUserIsDeniedEverything() {
        val anon = PermissionContext()
        assertFalse(SgPermissionEngine.canManagePlatform(anon))
        assertFalse(SgPermissionEngine.canAccessOrganisation(anon, "org_a"))
        assertFalse(SgPermissionEngine.canManageTeam(anon, "team_a"))
        assertFalse(SgPermissionEngine.canManageTournament(anon, "tourn_a"))
        assertFalse(SgPermissionEngine.canOperateMatch(anon, "tourn_a", "match_1"))
        assertFalse(SgPermissionEngine.canPublishContent(anon))
    }

    @Test
    fun superAdminHasFullGovernanceAcrossScopes() {
        val sa = PermissionContext(
            userId = "u_sa",
            isSuperAdmin = true,
            isEmailVerified = true,
            platformRoleIds = setOf(SystemPlatformRoles.SUPER_ADMIN),
            platformPermissions = setOf(PlatformPermissions.ALL)
        )
        assertTrue(SgPermissionEngine.hasRole(sa, SystemPlatformRoles.SUPER_ADMIN))
        assertTrue(SgPermissionEngine.canManagePlatform(sa, PlatformPermissions.MANAGE_SECURITY))
        assertTrue(SgPermissionEngine.canAccessOrganisation(sa, "org_any"))
        assertTrue(SgPermissionEngine.canManageTeam(sa, "team_any"))
        assertTrue(SgPermissionEngine.canManageTournament(sa, "tourn_any"))
        assertTrue(SgPermissionEngine.canOperateMatch(sa, "tourn_any", "match_99"))
        assertTrue(SgPermissionEngine.canPublishContent(sa, authorUid = "other_user", PublisherPermissions.PUBLISH_DIRECT))
    }

    @Test
    fun platformAdminRespectsGranularPermissions() {
        val pa = PermissionContext(
            userId = "u_pa",
            platformRoleIds = setOf(SystemPlatformRoles.PLATFORM_ADMIN),
            platformPermissions = setOf(
                PlatformPermissions.MANAGE_USERS,
                PlatformPermissions.MANAGE_TEAMS,
                PlatformPermissions.MANAGE_TOURNAMENTS
            )
        )
        assertTrue(SgPermissionEngine.canManagePlatform(pa, PlatformPermissions.MANAGE_USERS))
        assertFalse(SgPermissionEngine.canManagePlatform(pa, PlatformPermissions.ASSIGN_SUPER_ADMIN))
        assertFalse(SgPermissionEngine.canManagePlatform(pa, PlatformPermissions.MANAGE_XP))
    }

    @Test
    fun publisherCannotGainTeamOrTournamentRights() {
        val pub = PermissionContext(
            userId = "u_pub",
            platformRoleIds = setOf(SystemPlatformRoles.PUBLISHER),
            platformPermissions = PublisherPermissions.defaultPermissions.toSet()
        )
        assertTrue(SgPermissionEngine.canPublishContent(pub, authorUid = "u_pub", PublisherPermissions.CREATE_NEWS))
        assertTrue(SgPermissionEngine.canPublishContent(pub, authorUid = "u_pub", PublisherPermissions.EDIT_OWN_NEWS))
        assertFalse(SgPermissionEngine.canPublishContent(pub, authorUid = "u_other", PublisherPermissions.EDIT_OWN_NEWS))
        assertFalse(SgPermissionEngine.canManageTeam(pub, "team_a", ownerUid = "u_other"))
        assertFalse(SgPermissionEngine.canManageTournament(pub, "tourn_a", ownerUid = "u_other"))
        assertFalse(SgPermissionEngine.canAccessOrganisation(pub, "org_a"))
        assertFalse(SgPermissionEngine.canManagePlatform(pub, PlatformPermissions.MANAGE_USERS))
    }

    @Test
    fun organisationOwnerAndAdminAreIsolatedToOwnOrganisation() {
        val orgOwner = PermissionContext(
            userId = "u_org_owner",
            ownedOrgIds = setOf("org_a")
        )
        assertTrue(SgPermissionEngine.canAccessOrganisation(orgOwner, "org_a"))
        assertTrue(SgPermissionEngine.canManageOrganisation(orgOwner, "org_a"))
        assertFalse(SgPermissionEngine.canAccessOrganisation(orgOwner, "org_b"))
        assertFalse(SgPermissionEngine.canManageOrganisation(orgOwner, "org_b"))

        val orgAdmin = PermissionContext(
            userId = "u_org_admin",
            orgMemberships = mapOf("org_a" to ScopedMembership("org_a", "ORG_ADMIN", "ACTIVE"))
        )
        assertTrue(SgPermissionEngine.canManageOrganisation(orgAdmin, "org_a"))
        assertFalse(SgPermissionEngine.canManageOrganisation(orgAdmin, "org_b"))
    }

    @Test
    fun teamRolesAreStrictlyScopedToAssignedTeam() {
        val owner = PermissionContext(userId = "u_owner", ownedTeamIds = setOf("team_a"))
        assertTrue(SgPermissionEngine.canManageTeam(owner, "team_a"))
        assertFalse(SgPermissionEngine.canManageTeam(owner, "team_b"))

        val squadMgr = PermissionContext(
            userId = "u_squad",
            teamMemberships = mapOf(
                "team_a" to ScopedMembership("team_a", "SQUAD_MANAGER", "ACTIVE", setOf("MANAGE_SQUAD"))
            )
        )
        assertTrue(SgPermissionEngine.hasPermission(squadMgr, "MANAGE_SQUAD", PermissionScope.TEAM, "team_a"))
        assertFalse(SgPermissionEngine.hasPermission(squadMgr, "EDIT_TEAM_INFO", PermissionScope.TEAM, "team_a"))
        assertFalse(SgPermissionEngine.canManageTeam(squadMgr, "team_b", requiredPermission = "MANAGE_SQUAD"))

        val lineupMgr = PermissionContext(
            userId = "u_lineup",
            teamMemberships = mapOf(
                "team_a" to ScopedMembership("team_a", "LINEUP_MANAGER", "ACTIVE", setOf("MANAGE_LINEUPS"))
            )
        )
        assertTrue(SgPermissionEngine.canManageTeam(lineupMgr, "team_a", requiredPermission = "MANAGE_LINEUPS"))
        assertFalse(SgPermissionEngine.canManageTeam(lineupMgr, "team_a", requiredPermission = "MANAGE_MANAGERS"))

        val viewer = PermissionContext(
            userId = "u_viewer",
            teamMemberships = mapOf(
                "team_a" to ScopedMembership("team_a", "TEAM_VIEWER", "ACTIVE")
            )
        )
        assertFalse(SgPermissionEngine.canManageTeam(viewer, "team_a"))
    }

    @Test
    fun tournamentManagerAndMatchOperatorAreScopedToAssignedEvents() {
        val tMgr = PermissionContext(
            userId = "u_tmgr",
            tournamentMemberships = mapOf(
                "tourn_a" to ScopedMembership("tourn_a", "TOURNAMENT_MANAGER", "ACTIVE")
            )
        )
        assertTrue(SgPermissionEngine.canManageTournament(tMgr, "tourn_a"))
        assertFalse(SgPermissionEngine.canManageTournament(tMgr, "tourn_b"))
        assertTrue(SgPermissionEngine.canOperateMatch(tMgr, "tourn_a", "m_1"))
        assertFalse(SgPermissionEngine.canOperateMatch(tMgr, "tourn_b", "m_2"))

        val op = PermissionContext(
            userId = "u_op",
            matchOperatorMatchIds = setOf("m_10")
        )
        assertTrue(SgPermissionEngine.canOperateMatch(op, "tourn_x", "m_10"))
        assertFalse(SgPermissionEngine.canOperateMatch(op, "tourn_x", "m_11"))
        assertFalse(SgPermissionEngine.canManageTournament(op, "tourn_x"))
    }
}
