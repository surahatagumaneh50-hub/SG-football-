package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TournamentFormat(val title: String, val subtitle: String) {
    LEAGUE("League Format", "LaLiga-style single table, home & away fixtures"),
    CHAMPIONS_LEAGUE("Champions League", "League phase table plus playoff & knockout rounds"),
    WORLD_CUP("World Cup", "Groups A–D+ stage advancing to knockout bracket"),
    KNOCKOUT("Knockout", "Single elimination R32/R16/QF/SF/Final"),
    DOUBLE_ELIMINATION("Double Elimination", "Winners bracket, losers bracket & grand final"),
    SWISS("Swiss Format", "Performance-paired rounds & dynamic ranking"),
    CUSTOM("Custom Format", "Combine groups, rounds & custom qualification");

    companion object {
        fun fromRaw(raw: String?): TournamentFormat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LEAGUE
    }
}

enum class TournamentStatus(val label: String) {
    DRAFT("Draft"),
    PUBLISHED("Published"),
    ACTIVE("Active"),
    SUSPENDED("Suspended"),
    ARCHIVED("Archived"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): TournamentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class AdminRole(val displayName: String, val description: String) {
    TOURNAMENT_OWNER("Tournament Owner", "Full control over tournament & settings"),
    SUPER_ADMIN("Super Administrator", "Complete competition management"),
    TOURNAMENT_ADMIN("Tournament Administrator", "General tournament operations"),
    COMPETITION_MANAGER("Competition Manager", "Fixtures and round management"),
    MATCH_OFFICIAL("Match Official", "Match events and official scores"),
    TEAM_MANAGER("Team Manager", "Team players and squad registration"),
    MEDIA_MANAGER("Media Manager", "Photos, albums, and video highlights"),
    STATISTICIAN("Statistician", "Player & team statistics verification"),
    REFEREE("Referee", "Official match reports & discipline")
}

@Keep
@IgnoreExtraProperties
data class TournamentDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val adminRoles: Map<String, String> = emptyMap(),
    val adminPermissions: Map<String, List<String>> = emptyMap(),
    val requirePlayerApproval: Boolean = false,
    val organizationId: String = "",
    val createdBy: String = "",
    val name: String = "",
    val shortCode: String = "",
    val description: String = "",
    val country: String = "",
    val location: String = "",
    val season: String = "2026/27",
    val startDate: String = "",
    val endDate: String = "",
    val registrationDeadline: String = "",
    val format: String = TournamentFormat.LEAGUE.name,
    val status: String = TournamentStatus.PUBLISHED.name,
    val visibility: String = "PUBLIC",
    val registrationMode: String = "AUTOMATIC",
    val maxTeams: Long = 8L,
    val groupCount: Long = 2L,
    val winPoints: Long = 3L,
    val drawPoints: Long = 1L,
    val lossPoints: Long = 0L,
    val matchDurationMinutes: Long = 90L,
    val doubleRoundRobin: Boolean = true,
    val rulesText: String = "",
    val sponsorName: String = "",
    val livePreviewEnabled: Boolean = true,
    val liveStreamUrl: String = "",
    val livePreviewMessage: String = "",
    val shareSlug: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun buildLivePreviewUrl(): String {
        val base = SG_WEB_PREVIEW_BASE_URL.trimEnd('/')
        val cleanId = id.trim()
        val slugPart = shareSlug.trim().takeIf { it.isNotEmpty() }?.let { "&slug=$it" }.orEmpty()
        return "$base/?tournament=$cleanId&live=1$slugPart"
    }
}

const val SG_WEB_PREVIEW_BASE_URL = "https://ais-pre-aiuaqxx344vmp54bdf2fut-1000267654414.europe-west2.run.app"

@Keep
@IgnoreExtraProperties
data class TournamentTeamDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val name: String = "",
    val shortName: String = "",
    val country: String = "",
    val groupName: String = "",
    val coachName: String = "",
    val stadium: String = "",
    val primaryColorHex: String = "#00A8FF",
    val secondaryColorHex: String = "#FFFFFF",
    val seed: Long = 0L,
    val verified: Boolean = true,
    val tournamentId: String = "",
    val globalTeamId: String = "",
    val logoUrl: String = "",
    val city: String = "",
    val description: String = "",
    val email: String = "",
    val contact: String = "",
    val registrationStatus: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentPlayerDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val teamId: String = "",
    val teamName: String = "",
    val fullName: String = "",
    val nationality: String = "",
    val position: String = "MID",
    val shirtNumber: Long = 10L,
    val age: Long = 24L,
    val bio: String = "",
    val appearances: Long = 0L,
    val goals: Long = 0L,
    val assists: Long = 0L,
    val penalties: Long = 0L,
    val yellowCards: Long = 0L,
    val redCards: Long = 0L,
    val cleanSheets: Long = 0L,
    val saves: Long = 0L,
    val minutesPlayed: Long = 0L,
    val rating: Double = 7.0,
    val verified: Boolean = true,
    val tournamentId: String = "",
    val globalPlayerId: String = "",
    val globalTeamId: String = "",
    val photoUrl: String = "",
    val dateOfBirth: String = "",
    val squadRole: String = "RESERVE",
    val eligibilityStatus: String = "ELIGIBLE",
    val registrationStatus: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentMatchDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val homeTeamId: String = "",
    val homeTeamName: String = "",
    val homeShort: String = "",
    val homeColorHex: String = "#00A8FF",
    val awayTeamId: String = "",
    val awayTeamName: String = "",
    val awayShort: String = "",
    val awayColorHex: String = "#FF304F",
    val homeScore: Long = 0L,
    val awayScore: Long = 0L,
    val halfTimeScore: String = "",
    val roundName: String = "Matchday 1",
    val roundOrder: Long = 1L,
    val matchday: Long = 1L,
    val groupName: String = "",
    val bracketSlot: Long = 0L,
    val nextMatchId: String = "",
    val kickoffDate: String = "",
    val kickoffTime: String = "19:00",
    val venue: String = "",
    val referee: String = "",
    val assistantReferee1: String = "",
    val assistantReferee2: String = "",
    val fourthOfficial: String = "",
    val matchCommissioner: String = "",
    val matchOperatorId: String = "",
    val status: String = MatchStatus.SCHEDULED.name,
    val matchPhase: String = MatchPhase.NOT_STARTED.name,
    val minute: Long = 0L,
    val stoppageTime: Long = 0L,
    val stoppageTimeSeconds: Long = 0L,
    val accumulatedElapsedSeconds: Long = 0L,
    val regulationDurationMinutes: Long = 90L,
    val matchStatus: String = "",
    val currentPeriod: String = "",
    val kickoffAt: Timestamp? = null,
    val periodStartedAt: Timestamp? = null,
    val pausedAt: Timestamp? = null,
    val lastClockUpdateAt: Timestamp? = null,
    val pausedFlag: Boolean = false,
    val officialConfirmed: Boolean = false,
    val shootoutHomeScore: Long = 0L,
    val shootoutAwayScore: Long = 0L,
    val shootoutStatus: String = "NONE",
    val shootoutWinner: String = "",
    val notes: String = "",
    val tournamentId: String = "",
    val homeGlobalTeamId: String = "",
    val awayGlobalTeamId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentNewsDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val category: String = "Tournament News",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentMediaDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val title: String = "",
    val description: String = "",
    val mediaType: String = "PHOTO",
    val category: String = "Match Highlights",
    val mediaUrl: String = "",
    val albumName: String = "General",
    val uploaderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
