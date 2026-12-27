package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MatchStatus(val label: String) {
    SCHEDULED("Upcoming"),
    LIVE("Live"),
    FINISHED("Finished"),
    POSTPONED("Postponed"),
    CANCELLED("Cancelled"),
    ABANDONED("Abandoned");

    companion object {
        fun fromRaw(raw: String?): MatchStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SCHEDULED
    }
}

enum class MatchEventType {
    GOAL, ASSIST, YELLOW_CARD, RED_CARD, SUBSTITUTION, PENALTY, VAR, HALF_TIME, FULL_TIME
}

enum class PlayerPosition(val shortLabel: String) {
    GK("GK"),
    DEF("DEF"),
    MID("MID"),
    FWD("FWD");

    companion object {
        fun fromRaw(raw: String?): PlayerPosition =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MID
    }
}

data class TeamInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val country: String,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val coachName: String = "",
    val stadium: String = ""
)

data class CompetitionInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val country: String,
    val season: String,
    val primaryColorHex: String,
    val accentColorHex: String,
    val formatLabel: String = "League"
)

data class MatchEvent(
    val id: String,
    val minute: Int,
    val extraMinute: Int = 0,
    val type: MatchEventType,
    val isHome: Boolean,
    val playerName: String,
    val secondaryText: String = ""
)

data class LineupPlayer(
    val number: Int,
    val name: String,
    val position: PlayerPosition,
    val rating: Double,
    val pitchX: Float, // 0f..1f across pitch width
    val pitchY: Float  // 0f..1f along pitch half-length
)

data class MatchStatRow(
    val label: String,
    val homeValue: String,
    val awayValue: String,
    val homeWeight: Float
)

data class MatchCommentaryItem(
    val minute: String,
    val text: String,
    val isHighlight: Boolean = false
)

data class H2HSummary(
    val homeWins: Int,
    val draws: Int,
    val awayWins: Int,
    val recentMeetings: List<String>
)

data class MatchDetailItem(
    val id: String,
    val competitionId: String,
    val competitionName: String,
    val country: String,
    val homeTeam: TeamInfo,
    val awayTeam: TeamInfo,
    val homeScore: Int,
    val awayScore: Int,
    val halfTimeScore: String,
    val status: MatchStatus,
    val minute: Int,
    val matchPhase: String = MatchPhase.NOT_STARTED.name,
    val stoppageTime: Int = 0,
    val stoppageTimeSeconds: Long = 0L,
    val pausedFlag: Boolean = false,
    val officialConfirmed: Boolean = false,
    val kickoffAtMillis: Long? = null,
    val periodStartedAtMillis: Long? = null,
    val pausedAtMillis: Long? = null,
    val accumulatedElapsedSeconds: Long = 0L,
    val regulationDurationMinutes: Int = 90,
    val lastClockUpdateAtMillis: Long? = null,
    val isSyncPending: Boolean = false,
    val dateLabel: String,
    val timeLabel: String,
    val stadium: String,
    val referee: String,
    val attendance: String = "",
    val hasAuthorizedStream: Boolean = false,
    val streamUrl: String = "",
    val streamBroadcaster: String = "",
    val events: List<MatchEvent> = emptyList(),
    val stats: List<MatchStatRow> = emptyList(),
    val homeFormation: String = "4-3-3",
    val awayFormation: String = "4-2-3-1",
    val homeLineup: List<LineupPlayer> = emptyList(),
    val awayLineup: List<LineupPlayer> = emptyList(),
    val homeBench: List<String> = emptyList(),
    val awayBench: List<String> = emptyList(),
    val commentary: List<MatchCommentaryItem> = emptyList(),
    val h2h: H2HSummary = H2HSummary(0, 0, 0, emptyList()),
    val isDemo: Boolean = false
)

data class StandingRow(
    val position: Int,
    val teamId: String,
    val teamName: String,
    val shortName: String,
    val colorHex: String,
    val groupName: String = "",
    val played: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val goalDifference: Int,
    val points: Int,
    val form: List<String> = emptyList(),
    val zone: String = "" // CHAMPIONS, EUROPA, CONFERENCE, RELEGATION
)

data class PlayerLeaderboardEntry(
    val id: String,
    val name: String,
    val teamName: String,
    val teamColorHex: String,
    val nationality: String,
    val position: PlayerPosition,
    val appearances: Int,
    val goals: Int,
    val assists: Int,
    val yellowCards: Int,
    val redCards: Int,
    val cleanSheets: Int,
    val saves: Int,
    val savePct: Int,
    val rating: Double,
    val age: Int,
    val motm: Int
)

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val content: String,
    val category: String,
    val author: String,
    val dateLabel: String,
    val accentHex: String,
    val isDemo: Boolean = false
)

data class LiveBroadcastChannel(
    val id: String,
    val title: String,
    val broadcaster: String,
    val competitionName: String,
    val matchup: String,
    val scheduleLabel: String,
    val liveFlag: Boolean,
    val officialUrl: String,
    val accentHex: String,
    val isDemo: Boolean = false
)

data class FeaturedBannerItem(
    val id: String,
    val eyebrow: String,
    val headline: String,
    val subheadline: String,
    val ctaLabel: String,
    val targetRoute: String,
    val accentHex: String,
    val secondaryHex: String
)

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val displayName: String = "",
    val profilePhoto: String = "",
    val photoUrl: String = "",
    val authenticationProvider: String = "GOOGLE",
    val emailVerified: Boolean = false,
    val accountType: String = "NORMAL USER",
    val accountStatus: String = "ACTIVE",
    val status: String = "ACTIVE",
    val language: String = "en",
    val themeMode: String = "DARK",
    val favoriteTeams: List<String> = emptyList(),
    val favoriteLeagues: List<String> = emptyList(),
    val favoritePlayers: List<String> = emptyList(),
    val reminderMatchIds: List<String> = emptyList(),
    val notifyGoals: Boolean = true,
    val notifyKickoff: Boolean = true,
    val notifyCards: Boolean = true,
    val notifyNews: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotificationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "TOURNAMENT",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
