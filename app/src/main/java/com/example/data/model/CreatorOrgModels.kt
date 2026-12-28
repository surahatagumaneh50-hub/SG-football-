package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrganizationType(val label: String) {
    FOOTBALL_CLUB("Football Club"),
    FOOTBALL_ACADEMY("Football Academy"),
    FOOTBALL_ASSOCIATION("Football Association"),
    FOOTBALL_FEDERATION("Football Federation"),
    SPORTS_ORGANIZATION("Sports Organization"),
    TOURNAMENT_ORGANIZER("Tournament Organizer"),
    FOOTBALL_LEAGUE("Football League"),
    SCHOOL_FOOTBALL_ORG("School Football Organization"),
    COMMUNITY_FOOTBALL_ORG("Community Football Organization"),
    INDEPENDENT_ORGANIZER("Independent Organizer"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): OrganizationType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: INDEPENDENT_ORGANIZER
    }
}

enum class OrganizationMemberRole(
    val displayName: String,
    val description: String,
    val defaultPermissions: List<String>
) {
    ORG_OWNER(
        "Organization Owner",
        "Full control over organization, members, permissions & ownership transfer",
        TournamentPermission.ALL_NAMES + listOf("MANAGE_ORG", "MANAGE_MEMBERS", "CREATE_TOURNAMENTS", "DELETE_ORG")
    ),
    ORG_ADMIN(
        "Organization Administrator",
        "Manage organization details, create tournaments & manage assigned competitions",
        listOf("MANAGE_ORG", "MANAGE_MEMBERS", "CREATE_TOURNAMENTS", "MANAGE_TEAMS", "MANAGE_PLAYERS", "MANAGE_FIXTURES", "MANAGE_MATCHES")
    ),
    TOURNAMENT_MANAGER(
        "Tournament Manager",
        "Manage assigned tournaments, fixtures, teams, rounds & standings",
        listOf("MANAGE_TEAMS", "MANAGE_PLAYERS", "MANAGE_FIXTURES", "MANAGE_MATCHES", "MANAGE_STANDINGS")
    ),
    MATCH_OPERATOR(
        "Match Operator",
        "Update assigned matches, register goals, assists, penalties & cards",
        listOf("MANAGE_MATCHES", "UPDATE_SCORES", "REGISTER_GOALS", "MANAGE_PENALTIES")
    ),
    TEAM_MANAGER(
        "Team Manager",
        "Manage assigned teams, register players & maintain squads",
        listOf("MANAGE_TEAMS", "MANAGE_PLAYERS")
    ),
    MEDIA_MANAGER(
        "Media Manager",
        "Upload photos & videos, manage galleries & publish tournament media",
        listOf("UPLOAD_MEDIA", "PUBLISH_NEWS")
    ),
    STATISTICIAN(
        "Statistician",
        "Manage player statistics, verify match stats & correct permitted data",
        listOf("MANAGE_STATISTICS", "MANAGE_STANDINGS")
    ),
    VIEWER(
        "Viewer",
        "Read-only access to organization and tournament management information",
        emptyList()
    );

    companion object {
        fun fromRaw(raw: String?): OrganizationMemberRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VIEWER
    }
}

@Keep
@IgnoreExtraProperties
data class CreatorProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val phone: String = "",
    val country: String = "",
    val city: String = "",
    val defaultOrganizationId: String = "",
    val defaultLanguage: String = "en",
    val defaultVisibility: String = "PUBLIC",
    val notifyGoals: Boolean = true,
    val notifyMatches: Boolean = true,
    val notifyInvites: Boolean = true,
    val acceptedTerms: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrganizationDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val username: String = "",
    val orgType: String = OrganizationType.INDEPENDENT_ORGANIZER.name,
    val logoUrl: String = "",
    val coverImageUrl: String = "",
    val country: String = "",
    val city: String = "",
    val orgEmail: String = "",
    val contactPhone: String = "",
    val website: String = "",
    val description: String = "",
    val federation: String = "",
    val socialLinks: String = "",
    val publicProfileEnabled: Boolean = true,
    val showContactPublicly: Boolean = true,
    val defaultVisibility: String = "PUBLIC",
    val defaultLanguage: String = "en",
    val verificationStatus: String = "UNVERIFIED",
    val status: String = "ACTIVE",
    val followerUids: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val pageVisits: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrganizationMemberDoc(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = OrganizationMemberRole.VIEWER.name,
    val customRoleName: String = "",
    val permissions: List<String> = emptyList(),
    val assignedTournamentIds: List<String> = emptyList(),
    val invitationStatus: String = "ACCEPTED",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrganizationInvitationDoc(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val organizationName: String = "",
    val inviterUid: String = "",
    val inviterName: String = "",
    val inviteeEmail: String = "",
    val inviteeUid: String = "",
    val role: String = OrganizationMemberRole.TOURNAMENT_MANAGER.name,
    val permissions: List<String> = emptyList(),
    val assignedTournamentIds: List<String> = emptyList(),
    val inviteToken: String = "",
    val status: String = "PENDING",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrganizationCustomRoleDoc(
    @DocumentId val id: String = "",
    val organizationId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val iconName: String = "Shield",
    val colorHex: String = "#00A8FF",
    val scopeType: String = "ENTIRE_ORG",
    val scopedTeamIds: List<String> = emptyList(),
    val scopedTournamentIds: List<String> = emptyList(),
    val scopedDepartment: String = "",
    val permissions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
