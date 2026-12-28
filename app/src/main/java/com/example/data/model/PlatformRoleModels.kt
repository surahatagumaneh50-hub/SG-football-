package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * Granular platform-level permission keys.
 * Platform roles are strictly separate from organization-level and tournament-level roles.
 */
object PlatformPermissions {
    const val ALL = "ALL"
    const val MANAGE_USERS = "MANAGE_USERS"
    const val EDIT_USER_PROFILE = "EDIT_USER_PROFILE"
    const val SUSPEND_USERS = "SUSPEND_USERS"
    const val MANAGE_ROLES = "MANAGE_ROLES"
    const val ASSIGN_SUPER_ADMIN = "ASSIGN_SUPER_ADMIN"
    const val MANAGE_ORGANIZATIONS = "MANAGE_ORGANIZATIONS"
    const val MANAGE_TOURNAMENTS = "MANAGE_TOURNAMENTS"
    const val MANAGE_TEAMS = "MANAGE_TEAMS"
    const val MANAGE_PLAYERS = "MANAGE_PLAYERS"
    const val MANAGE_COMPETITIONS = "MANAGE_COMPETITIONS"
    const val MANAGE_MATCHES = "MANAGE_MATCHES"
    const val LIVE_CONTROL = "LIVE_CONTROL"
    const val CORRECT_MATCH_EVENTS = "CORRECT_MATCH_EVENTS"
    const val MANAGE_OPERATORS = "MANAGE_OPERATORS"
    const val MANAGE_CONTENT = "MANAGE_CONTENT"
    const val MANAGE_NEWS = "MANAGE_NEWS"
    const val MANAGE_BANNERS = "MANAGE_BANNERS"
    const val MANAGE_MEDIA = "MANAGE_MEDIA"
    const val MANAGE_ADS = "MANAGE_ADS"
    const val MANAGE_PREDICTIONS = "MANAGE_PREDICTIONS"
    const val MANAGE_POLLS = "MANAGE_POLLS"
    const val MANAGE_FANTASY = "MANAGE_FANTASY"
    const val MANAGE_XP = "MANAGE_XP"
    const val MODERATE_CONTENT = "MODERATE_CONTENT"
    const val REVIEW_REPORTS = "REVIEW_REPORTS"
    const val ISSUE_WARNINGS = "ISSUE_WARNINGS"
    const val VIEW_SUPPORT = "VIEW_SUPPORT"
    const val RESPOND_SUPPORT = "RESPOND_SUPPORT"
    const val MANAGE_DATA = "MANAGE_DATA"
    const val CORRECT_STATS = "CORRECT_STATS"
    const val VIEW_ANALYTICS = "VIEW_ANALYTICS"
    const val EXPORT_REPORTS = "EXPORT_REPORTS"
    const val MANAGE_SETTINGS = "MANAGE_SETTINGS"
    const val MANAGE_API = "MANAGE_API"
    const val VIEW_AUDIT_LOGS = "VIEW_AUDIT_LOGS"
    const val MANAGE_SECURITY = "MANAGE_SECURITY"

    data class PermissionDef(
        val key: String,
        val label: String,
        val group: String
    )

    val catalog: List<PermissionDef> = listOf(
        PermissionDef(ALL, "Complete platform access", "Core"),
        PermissionDef(MANAGE_USERS, "Manage all users", "Users & Roles"),
        PermissionDef(EDIT_USER_PROFILE, "Edit permitted user profiles", "Users & Roles"),
        PermissionDef(SUSPEND_USERS, "Suspend / reactivate accounts", "Users & Roles"),
        PermissionDef(MANAGE_ROLES, "Assign & remove platform roles", "Users & Roles"),
        PermissionDef(ASSIGN_SUPER_ADMIN, "Assign Super Admin role", "Security"),
        PermissionDef(MANAGE_SECURITY, "Manage security & permissions", "Security"),
        PermissionDef(VIEW_AUDIT_LOGS, "View audit logs", "Security"),
        PermissionDef(MANAGE_SETTINGS, "Manage platform settings", "System"),
        PermissionDef(MANAGE_API, "Manage API integrations", "System"),
        PermissionDef(MANAGE_ORGANIZATIONS, "Manage organizations", "Competitions"),
        PermissionDef(MANAGE_TOURNAMENTS, "Manage tournaments", "Competitions"),
        PermissionDef(MANAGE_COMPETITIONS, "Manage competitions", "Competitions"),
        PermissionDef(MANAGE_TEAMS, "Manage teams", "Competitions"),
        PermissionDef(MANAGE_PLAYERS, "Manage players", "Competitions"),
        PermissionDef(MANAGE_MATCHES, "Manage matches", "Match Operations"),
        PermissionDef(LIVE_CONTROL, "Monitor & control live matches", "Match Operations"),
        PermissionDef(MANAGE_OPERATORS, "Manage match operators", "Match Operations"),
        PermissionDef(CORRECT_MATCH_EVENTS, "Correct authorized match events", "Match Operations"),
        PermissionDef(MANAGE_DATA, "Manage football data quality", "Data & Stats"),
        PermissionDef(CORRECT_STATS, "Correct permitted statistics", "Data & Stats"),
        PermissionDef(MANAGE_CONTENT, "Manage public platform content", "Content & Media"),
        PermissionDef(MANAGE_NEWS, "Publish & edit football news", "Content & Media"),
        PermissionDef(MANAGE_BANNERS, "Manage platform banners", "Content & Media"),
        PermissionDef(MANAGE_MEDIA, "Approve & manage media uploads", "Content & Media"),
        PermissionDef(MANAGE_ADS, "Manage self-hosted banner & video ads", "Content & Media"),
        PermissionDef(MANAGE_PREDICTIONS, "Configure match predictions & scoring", "Competitions"),
        PermissionDef(MANAGE_POLLS, "Create, schedule & manage daily football polls", "Community & Games"),
        PermissionDef(MANAGE_FANTASY, "Manage fantasy competitions, gameweeks & scoring", "Community & Games"),
        PermissionDef(MANAGE_XP, "Configure XP rewards, levels & achievements", "Community & Games"),
        PermissionDef(PublisherPermissions.VIEW_DASHBOARD, "Open Publisher Dashboard", "Publisher"),
        PermissionDef(PublisherPermissions.CREATE_NEWS, "Create news articles & drafts", "Publisher"),
        PermissionDef(PublisherPermissions.EDIT_OWN_NEWS, "Edit own articles", "Publisher"),
        PermissionDef(PublisherPermissions.DELETE_OWN_DRAFTS, "Delete own draft articles", "Publisher"),
        PermissionDef(PublisherPermissions.UPLOAD_IMAGES, "Upload editorial images", "Publisher"),
        PermissionDef(PublisherPermissions.UPLOAD_VIDEOS, "Upload editorial videos", "Publisher"),
        PermissionDef(PublisherPermissions.SUBMIT_FOR_REVIEW, "Submit articles for approval", "Publisher"),
        PermissionDef(PublisherPermissions.PUBLISH_DIRECT, "Publish articles directly without review", "Publisher"),
        PermissionDef(PublisherPermissions.SCHEDULE_CONTENT, "Schedule future article publication", "Publisher"),
        PermissionDef(PublisherPermissions.VIEW_OWN_ANALYTICS, "View own content analytics", "Publisher"),
        PermissionDef(MODERATE_CONTENT, "Moderate & remove prohibited content", "Moderation & Support"),
        PermissionDef(REVIEW_REPORTS, "Review user & account reports", "Moderation & Support"),
        PermissionDef(ISSUE_WARNINGS, "Issue user warnings", "Moderation & Support"),
        PermissionDef(VIEW_SUPPORT, "View support requests", "Moderation & Support"),
        PermissionDef(RESPOND_SUPPORT, "Respond & investigate support cases", "Moderation & Support"),
        PermissionDef(VIEW_ANALYTICS, "View platform, user & match analytics", "Analytics"),
        PermissionDef(EXPORT_REPORTS, "Export authorized reports", "Analytics"),
        PermissionDef(AiFeaturePermissions.VIEW, "View AI Feature Builder & creations", "AI Studio"),
        PermissionDef(AiFeaturePermissions.CREATE, "Generate new AI features", "AI Studio"),
        PermissionDef(AiFeaturePermissions.EDIT, "Edit & refine AI features", "AI Studio"),
        PermissionDef(AiFeaturePermissions.TEST, "Run AI feature preview & tests", "AI Studio"),
        PermissionDef(AiFeaturePermissions.PUBLISH, "Approve & publish AI features", "AI Studio"),
        PermissionDef(AiFeaturePermissions.DISABLE, "Disable & rollback AI features", "AI Studio"),
        PermissionDef(AiFeaturePermissions.DELETE, "Archive & delete AI features", "AI Studio"),
        PermissionDef(AiFeaturePermissions.MANAGE_SETTINGS, "Manage AI Studio settings", "AI Studio")
    )

    fun labelFor(key: String): String =
        catalog.firstOrNull { it.key == key }?.label ?: key.replace('_', ' ').lowercase()
            .replaceFirstChar { it.uppercase() }
}

@Keep
@IgnoreExtraProperties
data class PlatformRoleDoc(
    @DocumentId val id: String = "",
    val roleId: String = "",
    val roleName: String = "",
    val description: String = "",
    val permissions: List<String> = emptyList(),
    @get:PropertyName("isSystemRole")
    @field:PropertyName("isSystemRole")
    val isSystemRole: Boolean = false,
    val badgeColorHex: String = "#00A8FF",
    val readOnly: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveId: String get() = roleId.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class PlatformRoleAssignmentDoc(
    @DocumentId val id: String = "",
    val assignmentId: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val userEmail: String = "",
    val roleId: String = "",
    val roleName: String = "",
    val assignedBy: String = "",
    val assignedByName: String = "",
    val status: String = "ACTIVE", // ACTIVE, REMOVED
    @ServerTimestamp val assignedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveId: String get() = assignmentId.ifBlank { id }
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
}

object SystemPlatformRoles {
    const val SUPER_ADMIN = "SUPER_ADMIN"
    const val PLATFORM_ADMIN = "PLATFORM_ADMIN"
    const val USER_MANAGER = "USER_MANAGER"
    const val CONTENT_MANAGER = "CONTENT_MANAGER"
    const val MODERATOR = "MODERATOR"
    const val SUPPORT_AGENT = "SUPPORT_AGENT"
    const val LIVE_MATCH_ADMIN = "LIVE_MATCH_ADMIN"
    const val DATA_MANAGER = "DATA_MANAGER"
    const val MEDIA_ADMIN = "MEDIA_ADMIN"
    const val PUBLISHER = "PUBLISHER"
    const val ANALYTICS_VIEWER = "ANALYTICS_VIEWER"

    val all: List<PlatformRoleDoc> = listOf(
        PlatformRoleDoc(
            id = SUPER_ADMIN,
            roleId = SUPER_ADMIN,
            roleName = "Super Admin",
            description = "Complete platform access including security, permissions, settings, API integrations, and role management. Only existing Super Admins may assign this role.",
            permissions = listOf(
                PlatformPermissions.ALL,
                PlatformPermissions.MANAGE_USERS,
                PlatformPermissions.MANAGE_ROLES,
                PlatformPermissions.ASSIGN_SUPER_ADMIN,
                PlatformPermissions.MANAGE_ORGANIZATIONS,
                PlatformPermissions.MANAGE_TOURNAMENTS,
                PlatformPermissions.MANAGE_TEAMS,
                PlatformPermissions.MANAGE_PLAYERS,
                PlatformPermissions.MANAGE_MATCHES,
                PlatformPermissions.LIVE_CONTROL,
                PlatformPermissions.MANAGE_SETTINGS,
                PlatformPermissions.MANAGE_API,
                PlatformPermissions.VIEW_ANALYTICS,
                PlatformPermissions.VIEW_AUDIT_LOGS,
                PlatformPermissions.MANAGE_SECURITY
            ),
            isSystemRole = true,
            badgeColorHex = "#FFC928"
        ),
        PlatformRoleDoc(
            id = PLATFORM_ADMIN,
            roleId = PLATFORM_ADMIN,
            roleName = "Platform Admin",
            description = "Day-to-day platform operations across users, organizations, tournaments, teams, players, content, and analytics. Cannot assign Super Admin or alter security settings.",
            permissions = listOf(
                PlatformPermissions.MANAGE_USERS,
                PlatformPermissions.MANAGE_ORGANIZATIONS,
                PlatformPermissions.MANAGE_TOURNAMENTS,
                PlatformPermissions.MANAGE_TEAMS,
                PlatformPermissions.MANAGE_PLAYERS,
                PlatformPermissions.MANAGE_CONTENT,
                PlatformPermissions.MANAGE_ADS,
                PlatformPermissions.MANAGE_MATCHES,
                PlatformPermissions.VIEW_ANALYTICS,
                PlatformPermissions.VIEW_AUDIT_LOGS
            ),
            isSystemRole = true,
            badgeColorHex = "#00A8FF"
        ),
        PlatformRoleDoc(
            id = USER_MANAGER,
            roleId = USER_MANAGER,
            roleName = "User Manager",
            description = "Search and view registered users, edit permitted profiles, suspend or reactivate accounts when authorized, and review account reports.",
            permissions = listOf(
                PlatformPermissions.MANAGE_USERS,
                PlatformPermissions.EDIT_USER_PROFILE,
                PlatformPermissions.SUSPEND_USERS,
                PlatformPermissions.REVIEW_REPORTS
            ),
            isSystemRole = true,
            badgeColorHex = "#38BDF8"
        ),
        PlatformRoleDoc(
            id = CONTENT_MANAGER,
            roleId = CONTENT_MANAGER,
            roleName = "Content Manager",
            description = "Publish and edit football news, articles, announcements, banners, and public platform content.",
            permissions = listOf(
                PlatformPermissions.MANAGE_CONTENT,
                PlatformPermissions.MANAGE_NEWS,
                PlatformPermissions.MANAGE_BANNERS
            ),
            isSystemRole = true,
            badgeColorHex = "#00D26A"
        ),
        PlatformRoleDoc(
            id = MODERATOR,
            roleId = MODERATOR,
            roleName = "Moderator",
            description = "Review user reports, moderate comments and content, remove prohibited items, issue warnings, and apply permitted restrictions.",
            permissions = listOf(
                PlatformPermissions.REVIEW_REPORTS,
                PlatformPermissions.MODERATE_CONTENT,
                PlatformPermissions.ISSUE_WARNINGS,
                PlatformPermissions.SUSPEND_USERS
            ),
            isSystemRole = true,
            badgeColorHex = "#FF6B4A"
        ),
        PlatformRoleDoc(
            id = SUPPORT_AGENT,
            roleId = SUPPORT_AGENT,
            roleName = "Support Agent",
            description = "View support requests, respond to users, investigate account issues, and track support cases without access to credentials or privileged role tools.",
            permissions = listOf(
                PlatformPermissions.VIEW_SUPPORT,
                PlatformPermissions.RESPOND_SUPPORT
            ),
            isSystemRole = true,
            badgeColorHex = "#9B87F5"
        ),
        PlatformRoleDoc(
            id = LIVE_MATCH_ADMIN,
            roleId = LIVE_MATCH_ADMIN,
            roleName = "Live Match Admin",
            description = "Monitor live matches, manage match operators, review live match events, correct authorized match info, and monitor score updates.",
            permissions = listOf(
                PlatformPermissions.LIVE_CONTROL,
                PlatformPermissions.MANAGE_OPERATORS,
                PlatformPermissions.CORRECT_MATCH_EVENTS,
                PlatformPermissions.MANAGE_MATCHES
            ),
            isSystemRole = true,
            badgeColorHex = "#FF304F"
        ),
        PlatformRoleDoc(
            id = DATA_MANAGER,
            roleId = DATA_MANAGER,
            roleName = "Data Manager",
            description = "Manage football data quality, review teams and players, correct permitted statistics, and maintain competition records.",
            permissions = listOf(
                PlatformPermissions.MANAGE_DATA,
                PlatformPermissions.MANAGE_TEAMS,
                PlatformPermissions.MANAGE_PLAYERS,
                PlatformPermissions.CORRECT_STATS,
                PlatformPermissions.MANAGE_COMPETITIONS
            ),
            isSystemRole = true,
            badgeColorHex = "#2DD4BF"
        ),
        PlatformRoleDoc(
            id = MEDIA_ADMIN,
            roleId = MEDIA_ADMIN,
            roleName = "Media Admin",
            description = "Manage platform media library, approve photos and videos, feature highlights, and review media uploads.",
            permissions = listOf(
                PlatformPermissions.MANAGE_MEDIA,
                PlatformPermissions.MANAGE_BANNERS
            ),
            isSystemRole = true,
            badgeColorHex = "#F472B6"
        ),
        PlatformRoleDoc(
            id = ANALYTICS_VIEWER,
            roleId = ANALYTICS_VIEWER,
            roleName = "Analytics Viewer",
            description = "Read-only access to platform statistics, user analytics, tournament metrics, match analytics, and authorized report exports.",
            permissions = listOf(
                PlatformPermissions.VIEW_ANALYTICS,
                PlatformPermissions.EXPORT_REPORTS
            ),
            isSystemRole = true,
            badgeColorHex = "#A7B0BE",
            readOnly = true
        ),
        PlatformRoleDoc(
            id = PUBLISHER,
            roleId = PUBLISHER,
            roleName = "Publisher",
            description = "Dedicated news, video, and image publishing role for authorized existing users. Does not grant Super Admin, user management, or platform settings access.",
            permissions = PublisherPermissions.defaultPermissions,
            isSystemRole = true,
            badgeColorHex = "#FF1493"
        )
    )

    val priorityOrder: List<String> = listOf(
        SUPER_ADMIN,
        PLATFORM_ADMIN,
        USER_MANAGER,
        LIVE_MATCH_ADMIN,
        DATA_MANAGER,
        CONTENT_MANAGER,
        MODERATOR,
        MEDIA_ADMIN,
        PUBLISHER,
        SUPPORT_AGENT,
        ANALYTICS_VIEWER
    )

    fun toLegacyAdminRole(roleId: String): PlatformAdminRole = when (roleId.uppercase()) {
        SUPER_ADMIN -> PlatformAdminRole.SUPER_ADMIN
        PLATFORM_ADMIN -> PlatformAdminRole.PLATFORM_ADMIN
        USER_MANAGER -> PlatformAdminRole.PLATFORM_ADMIN
        LIVE_MATCH_ADMIN -> PlatformAdminRole.MATCH_OPERATOR
        DATA_MANAGER -> PlatformAdminRole.STATISTICIAN
        CONTENT_MANAGER, MEDIA_ADMIN -> PlatformAdminRole.MEDIA_MANAGER
        PUBLISHER -> PlatformAdminRole.PUBLISHER
        MODERATOR, SUPPORT_AGENT, ANALYTICS_VIEWER -> PlatformAdminRole.PLATFORM_ADMIN
        else -> PlatformAdminRole.fromRaw(roleId)
    }

    fun highestPriorityRoleId(roleIds: Collection<String>): String? {
        if (roleIds.isEmpty()) return null
        return priorityOrder.firstOrNull { id -> roleIds.any { it.equals(id, ignoreCase = true) } }
            ?: roleIds.firstOrNull()
    }

    fun deterministicAssignmentId(userId: String, roleId: String): String {
        val cleanUid = userId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val cleanRole = roleId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "${cleanUid}__${cleanRole}".take(128)
    }

    fun sanitizeRoleId(rawName: String): String =
        rawName.trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "CUSTOM_ROLE" }

    fun mergeRolesWithDefaults(firestoreRoles: List<PlatformRoleDoc>): List<PlatformRoleDoc> {
        val byId = LinkedHashMap<String, PlatformRoleDoc>()
        all.forEach { byId[it.effectiveId] = it }
        firestoreRoles.forEach { r ->
            if (r.effectiveId.isNotBlank()) byId[r.effectiveId] = r
        }
        return byId.values.sortedWith(
            compareBy<PlatformRoleDoc>(
                { !it.isSystemRole },
                { priorityOrder.indexOf(it.effectiveId).let { idx -> if (idx < 0) 999 else idx } },
                { it.roleName.lowercase() }
            )
        )
    }

    fun canAccessNavSection(
        section: AdminNavSection,
        isSuperAdmin: Boolean,
        permissions: Set<String>
    ): Boolean {
        if (isSuperAdmin || PlatformPermissions.ALL in permissions) return true
        return when (section) {
            AdminNavSection.DASHBOARD -> true
            AdminNavSection.USERS_ROLES,
            AdminNavSection.USERS,
            AdminNavSection.TOURNAMENT_ADMINS ->
                PlatformPermissions.MANAGE_USERS in permissions ||
                    PlatformPermissions.MANAGE_ROLES in permissions ||
                    PlatformPermissions.SUSPEND_USERS in permissions ||
                    PlatformPermissions.VIEW_SUPPORT in permissions
            AdminNavSection.ORGANIZATIONS,
            AdminNavSection.TEAM_OWNERSHIP,
            AdminNavSection.REGISTRATION_REQUESTS ->
                PlatformPermissions.MANAGE_ORGANIZATIONS in permissions ||
                    PlatformPermissions.MANAGE_TEAMS in permissions
            AdminNavSection.SECURITY_CODES ->
                PlatformPermissions.MANAGE_SECURITY in permissions ||
                    PlatformPermissions.MANAGE_ORGANIZATIONS in permissions
            AdminNavSection.TOURNAMENTS,
            AdminNavSection.FIXTURE_GENERATOR ->
                PlatformPermissions.MANAGE_TOURNAMENTS in permissions ||
                    PlatformPermissions.VIEW_ANALYTICS in permissions
            AdminNavSection.PREDICTION_MANAGEMENT ->
                PlatformPermissions.MANAGE_PREDICTIONS in permissions ||
                    PlatformPermissions.MANAGE_TOURNAMENTS in permissions ||
                    PlatformPermissions.MANAGE_CONTENT in permissions
            AdminNavSection.COMPETITIONS ->
                PlatformPermissions.MANAGE_COMPETITIONS in permissions ||
                    PlatformPermissions.MANAGE_DATA in permissions
            AdminNavSection.TEAMS ->
                PlatformPermissions.MANAGE_TEAMS in permissions ||
                    PlatformPermissions.MANAGE_DATA in permissions
            AdminNavSection.PLAYERS ->
                PlatformPermissions.MANAGE_PLAYERS in permissions ||
                    PlatformPermissions.MANAGE_DATA in permissions ||
                    PlatformPermissions.CORRECT_STATS in permissions
            AdminNavSection.DB_OVERVIEW,
            AdminNavSection.DB_COUNTRIES ->
                PlatformPermissions.MANAGE_DATA in permissions ||
                    PlatformPermissions.MANAGE_COMPETITIONS in permissions
            AdminNavSection.DB_TEAMS ->
                PlatformPermissions.MANAGE_DATA in permissions ||
                    PlatformPermissions.MANAGE_TEAMS in permissions
            AdminNavSection.DB_PLAYERS ->
                PlatformPermissions.MANAGE_DATA in permissions ||
                    PlatformPermissions.MANAGE_PLAYERS in permissions
            AdminNavSection.REFEREES ->
                PlatformPermissions.MANAGE_MATCHES in permissions ||
                    PlatformPermissions.MANAGE_OPERATORS in permissions
            AdminNavSection.LIVE_CONTROL,
            AdminNavSection.LIVE_PREVIEW,
            AdminNavSection.MATCHES,
            AdminNavSection.GOALS_EVENTS,
            AdminNavSection.PENALTIES ->
                PlatformPermissions.LIVE_CONTROL in permissions ||
                    PlatformPermissions.MANAGE_MATCHES in permissions ||
                    PlatformPermissions.CORRECT_MATCH_EVENTS in permissions ||
                    PlatformPermissions.MANAGE_OPERATORS in permissions
            AdminNavSection.STANDINGS,
            AdminNavSection.STATISTICS ->
                PlatformPermissions.VIEW_ANALYTICS in permissions ||
                    PlatformPermissions.MANAGE_DATA in permissions ||
                    PlatformPermissions.CORRECT_STATS in permissions ||
                    PlatformPermissions.EXPORT_REPORTS in permissions
            AdminNavSection.MEDIA_CENTER ->
                PlatformPermissions.MANAGE_MEDIA in permissions ||
                    PlatformPermissions.MANAGE_BANNERS in permissions
            AdminNavSection.NEWS_ARTICLES ->
                PlatformPermissions.MANAGE_CONTENT in permissions ||
                    PlatformPermissions.MANAGE_NEWS in permissions ||
                    PlatformPermissions.MANAGE_BANNERS in permissions
            AdminNavSection.PUBLISHER_DASHBOARD ->
                PublisherPermissions.VIEW_DASHBOARD in permissions ||
                    PublisherPermissions.CREATE_NEWS in permissions ||
                    PlatformPermissions.MANAGE_NEWS in permissions ||
                    PlatformPermissions.MANAGE_CONTENT in permissions
            AdminNavSection.CONTENT_REVIEWS ->
                PlatformPermissions.MANAGE_NEWS in permissions ||
                    PlatformPermissions.MANAGE_CONTENT in permissions
            AdminNavSection.POLLS_ADMIN ->
                PlatformPermissions.MANAGE_POLLS in permissions ||
                    PlatformPermissions.MANAGE_CONTENT in permissions ||
                    PublisherPermissions.CREATE_NEWS in permissions
            AdminNavSection.FANTASY_ADMIN ->
                PlatformPermissions.MANAGE_FANTASY in permissions ||
                    PlatformPermissions.MANAGE_TOURNAMENTS in permissions
            AdminNavSection.XP_ADMIN ->
                PlatformPermissions.MANAGE_XP in permissions
            AdminNavSection.ADS_MANAGER ->
                PlatformPermissions.MANAGE_ADS in permissions ||
                    PlatformPermissions.MANAGE_CONTENT in permissions ||
                    PlatformPermissions.MANAGE_BANNERS in permissions
            AdminNavSection.NOTIFICATIONS ->
                PlatformPermissions.MANAGE_CONTENT in permissions ||
                    PlatformPermissions.MANAGE_USERS in permissions
            AdminNavSection.REPORTS ->
                PlatformPermissions.REVIEW_REPORTS in permissions ||
                    PlatformPermissions.MODERATE_CONTENT in permissions ||
                    PlatformPermissions.VIEW_SUPPORT in permissions ||
                    PlatformPermissions.RESPOND_SUPPORT in permissions
            AdminNavSection.AUDIT_LOGS ->
                PlatformPermissions.VIEW_AUDIT_LOGS in permissions
            AdminNavSection.AI_BUILDER ->
                AiFeaturePermissions.has(isSuperAdmin, permissions, AiFeaturePermissions.CREATE) ||
                    AiFeaturePermissions.has(isSuperAdmin, permissions, AiFeaturePermissions.EDIT)
            AdminNavSection.AI_CREATIONS,
            AdminNavSection.AI_TEMPLATES,
            AdminNavSection.AI_ACTIVITY_LOGS ->
                AiFeaturePermissions.has(isSuperAdmin, permissions, AiFeaturePermissions.VIEW)
            AdminNavSection.AI_PREVIEW_TEST ->
                AiFeaturePermissions.has(isSuperAdmin, permissions, AiFeaturePermissions.TEST)
            AdminNavSection.AI_PUBLISHED ->
                AiFeaturePermissions.has(isSuperAdmin, permissions, AiFeaturePermissions.PUBLISH) ||
                    AiFeaturePermissions.has(isSuperAdmin, permissions, AiFeaturePermissions.DISABLE)
            AdminNavSection.AI_SETTINGS ->
                AiFeaturePermissions.has(isSuperAdmin, permissions, AiFeaturePermissions.MANAGE_SETTINGS)
            AdminNavSection.FOOTBALL_API ->
                PlatformPermissions.MANAGE_API in permissions
            AdminNavSection.PLATFORM_SETTINGS ->
                PlatformPermissions.MANAGE_SETTINGS in permissions ||
                    PlatformPermissions.MANAGE_SECURITY in permissions
        }
    }
}
