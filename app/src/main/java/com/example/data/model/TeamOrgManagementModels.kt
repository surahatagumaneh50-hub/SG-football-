package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Granular team management permissions enforced both in Firestore security rules
 * and in the Team Management Dashboard UI.
 */
object TeamPermissions {
    const val EDIT_TEAM_INFO = "EDIT_TEAM_INFO"
    const val EDIT_SENSITIVE_INFO = "EDIT_SENSITIVE_INFO"
    const val MANAGE_SQUAD = "MANAGE_SQUAD"
    const val MANAGE_LINEUPS = "MANAGE_LINEUPS"
    const val VIEW_MATCHES = "VIEW_MATCHES"
    const val MANAGE_MATCH_PREP = "MANAGE_MATCH_PREP"
    const val MANAGE_TOURNAMENTS = "MANAGE_TOURNAMENTS"
    const val APPROVE_REGISTRATIONS = "APPROVE_REGISTRATIONS"
    const val CREATE_NEWS = "CREATE_NEWS"
    const val PUBLISH_NEWS_DIRECT = "PUBLISH_NEWS_DIRECT"
    const val APPROVE_NEWS = "APPROVE_NEWS"
    const val MANAGE_MEDIA = "MANAGE_MEDIA"
    const val MANAGE_STATS = "MANAGE_STATS"
    const val MANAGE_MANAGERS = "MANAGE_MANAGERS"
    const val MANAGE_INVITATIONS = "MANAGE_INVITATIONS"
    const val MANAGE_SECURITY_CODES = "MANAGE_SECURITY_CODES"
    const val MANAGE_SETTINGS = "MANAGE_SETTINGS"
    const val VIEW_ACTIVITY_LOGS = "VIEW_ACTIVITY_LOGS"

    val ALL: List<String> = listOf(
        EDIT_TEAM_INFO, EDIT_SENSITIVE_INFO, MANAGE_SQUAD, MANAGE_LINEUPS,
        VIEW_MATCHES, MANAGE_MATCH_PREP, MANAGE_TOURNAMENTS, APPROVE_REGISTRATIONS,
        CREATE_NEWS, PUBLISH_NEWS_DIRECT, APPROVE_NEWS, MANAGE_MEDIA, MANAGE_STATS,
        MANAGE_MANAGERS, MANAGE_INVITATIONS, MANAGE_SECURITY_CODES, MANAGE_SETTINGS,
        VIEW_ACTIVITY_LOGS
    )
}

/**
 * 8 predefined team management roles (Module 2).
 */
enum class TeamManagementRole(
    val label: String,
    val description: String,
    val defaultPermissions: List<String>
) {
    TEAM_OWNER(
        "Team Owner",
        "Full control over team ownership, settings, security codes, managers & approvals",
        TeamPermissions.ALL
    ),
    TEAM_ADMIN(
        "Team Admin",
        "Full operational control except ownership transfer and owner revocation",
        TeamPermissions.ALL.filterNot { it == TeamPermissions.EDIT_SENSITIVE_INFO }
    ),
    SQUAD_MANAGER(
        "Squad Manager",
        "Register players, update squad numbers, roles & transfers",
        listOf(TeamPermissions.MANAGE_SQUAD, TeamPermissions.VIEW_MATCHES, TeamPermissions.VIEW_ACTIVITY_LOGS)
    ),
    LINEUP_MANAGER(
        "Lineup Manager",
        "Create starting XIs, substitutes, formations & match preparation",
        listOf(TeamPermissions.MANAGE_LINEUPS, TeamPermissions.VIEW_MATCHES, TeamPermissions.MANAGE_MATCH_PREP)
    ),
    TEAM_MEDIA_MANAGER(
        "Team Media Manager",
        "Upload team logos, covers, photos, videos & galleries",
        listOf(TeamPermissions.MANAGE_MEDIA, TeamPermissions.VIEW_MATCHES)
    ),
    TEAM_NEWS_EDITOR(
        "Team News Editor",
        "Write, schedule & manage team news and announcements",
        listOf(TeamPermissions.CREATE_NEWS, TeamPermissions.VIEW_MATCHES)
    ),
    TEAM_STATISTICIAN(
        "Team Statistician",
        "Maintain and review team and player performance statistics",
        listOf(TeamPermissions.MANAGE_STATS, TeamPermissions.VIEW_MATCHES)
    ),
    TEAM_VIEWER(
        "Team Viewer",
        "Read-only access to the team management dashboard",
        listOf(TeamPermissions.VIEW_MATCHES)
    );

    companion object {
        val assignableRoles: List<TeamManagementRole> =
            entries.filter { it != TEAM_OWNER }

        fun fromRaw(raw: String?): TeamManagementRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TEAM_VIEWER
    }
}

enum class TeamRegistrationPolicy(val label: String, val description: String) {
    OPEN("Open (Owner Review)", "Organizers can submit registration requests; owner approves"),
    APPROVAL_REQUIRED("Approval Required", "Every tournament registration requires explicit owner approval"),
    CODE_REQUIRED("Security Code Required", "Organizers must provide a valid hashed team code AND obtain owner approval");

    companion object {
        fun fromRaw(raw: String?): TeamRegistrationPolicy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: APPROVAL_REQUIRED
    }
}

enum class OrgRoleScopeType(val label: String) {
    ENTIRE_ORG("Entire Organization"),
    SELECTED_TEAMS("Selected Teams"),
    SELECTED_TOURNAMENTS("Selected Tournaments"),
    SELECTED_DEPARTMENTS("Selected Departments"),
    READ_ONLY("Read-Only");

    companion object {
        fun fromRaw(raw: String?): OrgRoleScopeType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ENTIRE_ORG
    }
}

object OrgPermissionCategories {
    val ORGANIZATION = listOf("MANAGE_ORG", "MANAGE_MEMBERS", "MANAGE_ROLES", "VIEW_ANALYTICS", "VIEW_ACTIVITY_LOGS")
    val TEAMS = listOf("MANAGE_TEAMS", "REQUEST_TEAM_REGISTRATION", "MANAGE_PLAYERS", "MANAGE_LINEUPS")
    val TOURNAMENTS = listOf("CREATE_TOURNAMENTS", "MANAGE_FIXTURES", "MANAGE_MATCHES", "UPDATE_SCORES", "REGISTER_GOALS", "MANAGE_PENALTIES", "MANAGE_STANDINGS", "MANAGE_STATISTICS")
    val MEDIA = listOf("UPLOAD_MEDIA", "PUBLISH_NEWS", "MODERATE_CONTENT")
    val ADMIN = listOf("APPROVE_REGISTRATIONS", "MANAGE_INVITATIONS", "EXPORT_DATA", "DELETE_ORG")

    val ALL_BY_CATEGORY: List<Pair<String, List<String>>> = listOf(
        "Organization" to ORGANIZATION,
        "Teams" to TEAMS,
        "Tournaments" to TOURNAMENTS,
        "Media & News" to MEDIA,
        "Administration" to ADMIN
    )

    fun prettyLabel(perm: String): String =
        perm.lowercase().split('_').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
}

enum class RegistrationRequestStatus(val label: String) {
    DRAFT("Draft"),
    AUTHORIZATION_REQUIRED("Auth Required"),
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): RegistrationRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_APPROVAL
    }
}

enum class TeamNewsStatus(val label: String) {
    DRAFT("Draft"),
    PENDING_APPROVAL("Pending Approval"),
    PUBLISHED("Published"),
    SCHEDULED("Scheduled"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String?): TeamNewsStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

/**
 * `/teamOwnerships/{teamId}` — authoritative ownership & dispute state for a global team.
 */
@Keep
@IgnoreExtraProperties
data class TeamOwnershipDoc(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val organizationId: String = "",
    val previousOwnerUid: String = "",
    val verificationStatus: String = "UNVERIFIED",
    val disputeStatus: String = "NONE", // NONE, UNDER_REVIEW, RESOLVED
    val disputeNotes: String = "",
    @ServerTimestamp val assignedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * `/teamMembers/{teamId}_{userId}` — scoped team manager membership & permissions.
 */
@Keep
@IgnoreExtraProperties
data class TeamMemberDoc(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = TeamManagementRole.TEAM_VIEWER.name,
    val permissions: List<String> = emptyList(),
    val canEditSensitiveInfo: Boolean = false,
    val status: String = "ACTIVE", // ACTIVE, REVOKED, SUSPENDED
    val invitedByUid: String = "",
    val inviteId: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * `/teamInvitations/{inviteId}` — username/email/link invitations to manage a team.
 */
@Keep
@IgnoreExtraProperties
data class TeamInvitationDoc(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val inviterUid: String = "",
    val inviterName: String = "",
    val inviteeUid: String = "",
    val inviteeUsername: String = "",
    val inviteeEmail: String = "",
    val inviteType: String = "EMAIL", // USERNAME, EMAIL, LINK
    val role: String = TeamManagementRole.SQUAD_MANAGER.name,
    val permissions: List<String> = emptyList(),
    val inviteToken: String = "",
    val status: String = "PENDING", // PENDING, ACCEPTED, REJECTED, EXPIRED, REVOKED
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * `/teamSecurityCodes/{codeId}` — salted SHA-256 hashed team registration codes.
 * Plaintext codes are NEVER stored in Firestore or exposed publicly.
 */
@Keep
@IgnoreExtraProperties
data class TeamSecurityCodeDoc(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val ownerUid: String = "",
    val label: String = "Tournament Registration Code",
    val codeHash: String = "",
    val codeSalt: String = "",
    val codeHintLast4: String = "",
    val maxUses: Long = 1L,
    val usesCount: Long = 0L,
    val failedAttempts: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE, REVOKED, EXPIRED, EXHAUSTED
    val revokedReason: String = "",
    val expiresAt: Timestamp? = null,
    val lockedUntil: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * `/teamRegistrationRequests/{requestId}` — tournament organiser requests to register
 * an existing global team into a tournament. Owner approval is always required.
 */
@Keep
@IgnoreExtraProperties
data class TeamRegistrationRequestDoc(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentName: String = "",
    val organizationId: String = "",
    val organizationName: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val teamOwnerUid: String = "",
    val requestedByUid: String = "",
    val requestedByName: String = "",
    val requestedByEmail: String = "",
    val message: String = "",
    val securityCodeId: String = "",
    val codeVerified: Boolean = false,
    val status: String = RegistrationRequestStatus.PENDING_APPROVAL.name,
    val decisionReason: String = "",
    val decidedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val decidedAt: Timestamp? = null
)

/**
 * `/teamNews/{newsId}` — independent team news & announcements with optional owner approval.
 */
@Keep
@IgnoreExtraProperties
data class TeamNewsDoc(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val organizationId: String = "",
    val tournamentIds: List<String> = emptyList(),
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val category: String = "ANNOUNCEMENT", // ANNOUNCEMENT, MATCH_PREVIEW, TRANSFER, INJURY, YOUTH, GENERAL
    val coverImageUrl: String = "",
    val status: String = TeamNewsStatus.DRAFT.name,
    val visibility: String = "PUBLIC",
    val authorUid: String = "",
    val authorName: String = "",
    val approvedByUid: String = "",
    val scheduledFor: Timestamp? = null,
    val publishedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * `/organisationMedia/{mediaId}` — organisation-level photos & videos separate from individual teams.
 */
@Keep
@IgnoreExtraProperties
data class OrgMediaDoc(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val description: String = "",
    val mediaType: String = "PHOTO", // PHOTO, VIDEO
    val category: String = "EVENT",
    val url: String = "",
    val visibility: String = "PUBLIC",
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * `/activityLogs/{logId}` — append-only, immutable audit trail for teams, organisations,
 * security codes, invitations, ownership transfers, and registration decisions.
 */
@Keep
@IgnoreExtraProperties
data class ActivityLogDoc(
    @DocumentId val id: String = "",
    val scopeType: String = "TEAM", // TEAM, ORGANIZATION, TOURNAMENT, PLATFORM
    val scopeId: String = "",
    val teamId: String = "",
    val organizationId: String = "",
    val tournamentId: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val outcome: String = "SUCCESS", // SUCCESS, DENIED, FAILED, WARNING
    val previousValue: String = "",
    val newValue: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
