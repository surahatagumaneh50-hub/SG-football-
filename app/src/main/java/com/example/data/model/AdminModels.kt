package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val PLATFORM_OWNER_EMAIL = "surahatagumaneh50@gmail.com"

enum class PlatformAdminRole(
    val title: String,
    val description: String,
    val defaultPermissions: List<String>
) {
    SUPER_ADMIN(
        "Platform Super Admin",
        "Complete platform control, roles, API metadata & security settings",
        listOf("ALL", "MANAGE_ROLES", "MANAGE_SETTINGS", "MANAGE_API", "LIVE_CONTROL", "TOURNAMENTS", "MATCHES", "TEAMS", "PLAYERS", "REFEREES", "MEDIA", "NEWS", "USERS", "REPORTS", "AUDIT")
    ),
    PLATFORM_ADMIN(
        "Platform Administrator",
        "Day-to-day platform operations without Super Admin delegation",
        listOf("LIVE_CONTROL", "TOURNAMENTS", "MATCHES", "TEAMS", "PLAYERS", "REFEREES", "MEDIA", "NEWS", "USERS", "REPORTS", "AUDIT")
    ),
    TOURNAMENT_OWNER(
        "Tournament Owner",
        "Full control over assigned tournaments and staff",
        listOf("TOURNAMENTS", "MATCHES", "LIVE_CONTROL", "TEAMS", "PLAYERS", "MEDIA", "NEWS", "AUDIT")
    ),
    TOURNAMENT_ADMIN(
        "Tournament Administrator",
        "Operations, approvals & scheduling inside assigned tournaments",
        listOf("TOURNAMENTS", "MATCHES", "LIVE_CONTROL", "TEAMS", "PLAYERS", "MEDIA", "NEWS")
    ),
    COMPETITION_MANAGER(
        "Competition Manager",
        "Fixtures, rounds, groups, standings & competition setup",
        listOf("MATCHES", "TEAMS", "STANDINGS", "STATISTICS")
    ),
    MATCH_OPERATOR(
        "Match Operator",
        "Live match control console, goals, penalties & event timeline",
        listOf("LIVE_CONTROL", "EVENTS", "PENALTIES")
    ),
    REFEREE(
        "Referee",
        "Match official reports, cards, decisions & penalty confirmations",
        listOf("REFEREES", "EVENTS", "PENALTIES")
    ),
    STATISTICIAN(
        "Statistician",
        "Verify goals, assists, player ratings & leaderboard tables",
        listOf("STANDINGS", "STATISTICS", "PLAYERS")
    ),
    TEAM_MANAGER(
        "Team Manager",
        "Manage team info, squads, shirt numbers & player transfers",
        listOf("TEAMS", "PLAYERS")
    ),
    MEDIA_MANAGER(
        "Media Manager",
        "Upload, moderate & feature photos, highlights & news articles",
        listOf("MEDIA", "NEWS")
    );

    companion object {
        fun fromRaw(raw: String?): PlatformAdminRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MATCH_OPERATOR
    }
}

enum class MatchPhase(val label: String) {
    NOT_STARTED("Not Started"),
    FIRST_HALF("1st Half"),
    HALF_TIME("Half-Time"),
    SECOND_HALF("2nd Half"),
    EXTRA_TIME_1("ET 1st Half"),
    EXTRA_TIME_HT("ET Half-Time"),
    EXTRA_TIME_2("ET 2nd Half"),
    PENALTY_SHOOTOUT("Penalties"),
    FULL_TIME("Full-Time"),
    POSTPONED("Postponed"),
    ABANDONED("Abandoned"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): MatchPhase =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOT_STARTED
    }
}

enum class LiveEventType(
    val label: String,
    val isGoal: Boolean = false,
    val isCard: Boolean = false,
    val isPenaltyEvent: Boolean = false,
    val badgeColorHex: String = "#00A8FF"
) {
    GOAL("Normal Goal", isGoal = true, badgeColorHex = "#00D26A"),
    PENALTY_GOAL("Penalty Goal", isGoal = true, isPenaltyEvent = true, badgeColorHex = "#00D26A"),
    OWN_GOAL("Own Goal", isGoal = true, badgeColorHex = "#FF304F"),
    FREE_KICK_GOAL("Free Kick Goal", isGoal = true, badgeColorHex = "#00D26A"),
    HEADER_GOAL("Header Goal", isGoal = true, badgeColorHex = "#00D26A"),
    COUNTER_ATTACK_GOAL("Counter-Attack Goal", isGoal = true, badgeColorHex = "#00D26A"),
    OTHER_GOAL("Other", isGoal = true, badgeColorHex = "#00D26A"),
    EXTRA_TIME_GOAL("Extra-Time Goal", isGoal = true, badgeColorHex = "#38BDF8"),
    SHOOTOUT_GOAL("Shootout Goal", isGoal = false, isPenaltyEvent = true, badgeColorHex = "#38BDF8"),
    PENALTY_AWARDED("Penalty Awarded", isPenaltyEvent = true, badgeColorHex = "#FFC928"),
    PENALTY_MISSED("Penalty Missed", isPenaltyEvent = true, badgeColorHex = "#FF304F"),
    PENALTY_SAVED("Penalty Saved", isPenaltyEvent = true, badgeColorHex = "#38BDF8"),
    PENALTY_RETAKEN("Penalty Retaken", isPenaltyEvent = true, badgeColorHex = "#FFC928"),
    PENALTY_CANCELLED("Penalty Cancelled", isPenaltyEvent = true, badgeColorHex = "#A7B0BE"),
    YELLOW_CARD("Yellow Card", isCard = true, badgeColorHex = "#FFC928"),
    SECOND_YELLOW("Second Yellow", isCard = true, badgeColorHex = "#FFC928"),
    RED_CARD("Red Card", isCard = true, badgeColorHex = "#FF304F"),
    SUBSTITUTION("Substitution", badgeColorHex = "#38BDF8"),
    INJURY("Injury", badgeColorHex = "#FF304F"),
    VAR_DECISION("VAR Decision", badgeColorHex = "#FFC928"),
    OFFSIDE("Offside", badgeColorHex = "#A7B0BE"),
    CORNER("Corner", badgeColorHex = "#38BDF8"),
    FREE_KICK("Free Kick", badgeColorHex = "#38BDF8"),
    KICKOFF("Kickoff", badgeColorHex = "#00D26A"),
    HALF_TIME("Half-Time", badgeColorHex = "#A7B0BE"),
    FULL_TIME("Full-Time", badgeColorHex = "#00A8FF"),
    CLOCK_PAUSED("Clock Paused", badgeColorHex = "#FFC928"),
    CLOCK_RESUMED("Clock Resumed", badgeColorHex = "#00D26A"),
    STOPPAGE_ADDED("Stoppage Time", badgeColorHex = "#38BDF8"),
    FORMATION_CHANGE("Formation Change", badgeColorHex = "#38BDF8"),
    CAPTAIN_CHANGE("Captain Change", badgeColorHex = "#FFC928");

    companion object {
        val goalTypes: List<LiveEventType> = listOf(
            GOAL, PENALTY_GOAL, FREE_KICK_GOAL, HEADER_GOAL, OWN_GOAL, COUNTER_ATTACK_GOAL, OTHER_GOAL, EXTRA_TIME_GOAL, SHOOTOUT_GOAL
        )

        val quickGoalTypes: List<LiveEventType> = listOf(
            GOAL, PENALTY_GOAL, FREE_KICK_GOAL, HEADER_GOAL, OWN_GOAL, COUNTER_ATTACK_GOAL, OTHER_GOAL
        )

        fun fromRaw(raw: String?): LiveEventType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOAL
    }
}

enum class AdminNavSection(val title: String, val group: String) {
    DASHBOARD("Dashboard", "Overview"),
    LIVE_CONTROL("Live Control Center", "Match Operations"),
    MATCHES("Matches", "Match Operations"),
    GOALS_EVENTS("Goals & Events", "Match Operations"),
    PENALTIES("Penalties", "Match Operations"),
    TOURNAMENTS("Tournaments", "Competitions"),
    FIXTURE_GENERATOR("Fixture Generator", "Competitions"),
    COMPETITIONS("Competitions", "Competitions"),
    TEAMS("Teams", "Competitions"),
    PLAYERS("Players", "Competitions"),
    REFEREES("Referees", "Competitions"),
    DB_OVERVIEW("Database Overview", "Football Database"),
    DB_COUNTRIES("Countries", "Football Database"),
    DB_TEAMS("Teams", "Football Database"),
    DB_PLAYERS("Players", "Football Database"),
    STANDINGS("Standings", "Analytics"),
    STATISTICS("Statistics", "Analytics"),
    PREDICTION_MANAGEMENT("Predictions", "Platform Management"),
    USERS_ROLES("Users & Roles", "Platform Management"),
    USERS("Users", "Platform Management"),
    ORGANIZATIONS("Organizations", "Platform Management"),
    TOURNAMENT_ADMINS("Tournament Admins", "Platform Management"),
    MEDIA_CENTER("Media Center", "Content & Comms"),
    NEWS_ARTICLES("News & Articles", "Content & Comms"),
    ADS_MANAGER("Ads Manager", "Content & Comms"),
    NOTIFICATIONS("Notifications", "Content & Comms"),
    REPORTS("Reports & Moderation", "Content & Comms"),
    AI_BUILDER("Feature Builder", "AI Studio"),
    AI_CREATIONS("My AI Creations", "AI Studio"),
    AI_TEMPLATES("Feature Templates", "AI Studio"),
    AI_PREVIEW_TEST("Preview & Testing", "AI Studio"),
    AI_PUBLISHED("Published Features", "AI Studio"),
    AI_SETTINGS("AI Settings", "AI Studio"),
    AI_ACTIVITY_LOGS("AI Activity Logs", "AI Studio"),
    FOOTBALL_API("Football Data API", "System"),
    AUDIT_LOGS("Audit Logs", "System"),
    PLATFORM_SETTINGS("Platform Settings", "System")
}

@Keep
@IgnoreExtraProperties
data class AdminProfileDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = PlatformAdminRole.MATCH_OPERATOR.name,
    val status: String = "ACTIVE",
    val assignedTournamentIds: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchEventDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val matchId: String = "",
    val tournamentId: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val teamSide: String = "HOME",
    val playerId: String = "",
    val playerName: String = "",
    val assistPlayerId: String = "",
    val assistPlayerName: String = "",
    val eventType: String = LiveEventType.GOAL.name,
    val minute: Long = 0L,
    val extraMinute: Long = 0L,
    val period: String = "",
    val description: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "",
    val isPenaltyInPlay: Boolean = false,
    val verificationStatus: String = "CONFIRMED",
    val createdBy: String = "",
    val correctedBy: String = "",
    val correctionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PenaltyAttemptDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val matchId: String = "",
    val mode: String = "SHOOTOUT",
    val teamSide: String = "HOME",
    val teamId: String = "",
    val teamName: String = "",
    val shooterId: String = "",
    val shooterName: String = "",
    val goalkeeperName: String = "",
    val attemptNumber: Long = 1L,
    val minute: Long = 120L,
    val outcome: String = "SCORED",
    val notes: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RefereeDoc(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val nationality: String = "",
    val licenseLevel: String = "FIFA International",
    val status: String = "AVAILABLE",
    val matchCount: Long = 0L,
    val photoUrl: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompetitionDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val country: String = "",
    val season: String = "2026/27",
    val formatLabel: String = "League",
    val status: String = "ACTIVE",
    val primaryColorHex: String = "#00A8FF",
    val featuredFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformNewsDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val category: String = "Breaking News",
    val authorName: String = "SG Editorial",
    val status: String = "DRAFT",
    val featuredFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformMediaDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val mediaType: String = "PHOTO",
    val category: String = "Match Highlights",
    val mediaUrl: String = "",
    val status: String = "PENDING",
    val featuredFlag: Boolean = false,
    val tournamentId: String = "",
    val uploaderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReportDoc(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = "COMMENT",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BroadcastNotificationDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val audience: String = "ALL_USERS",
    val targetId: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApiConfigDoc(
    @DocumentId val id: String = "",
    val providerName: String = "Live API Proxy",
    val connectionStatus: String = "DISCONNECTED",
    val syncEnabled: Boolean = false,
    val lastSyncLabel: String = "Never synced",
    val dailyQuota: Long = 1000L,
    val usedQuota: Long = 0L,
    val lastError: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettingsDoc(
    @DocumentId val id: String = "global",
    val platformName: String = "SG Football",
    val tagline: String = "Live. Score. Enjoy.",
    val maintenanceMode: Boolean = false,
    val allowNewRegistrations: Boolean = true,
    val allowTournamentCreation: Boolean = true,
    val sessionTimeoutMinutes: Long = 60L,
    val requireTwoFactorForAdmins: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformAuditLogDoc(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorName: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/** Aggregates a tournament match with its parent tournament metadata for global Live Control Center views. */
data class AdminMatchRef(
    val tournamentId: String,
    val tournamentName: String,
    val tournamentOwnerId: String,
    val tournamentMemberUids: List<String>,
    val match: TournamentMatchDoc
)
