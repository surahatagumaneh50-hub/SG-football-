package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class LineupStatus(val label: String) {
    DRAFT("Draft"),
    CONFIRMED("Confirmed"),
    PUBLISHED("Published");

    companion object {
        fun fromRaw(raw: String): LineupStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class SubstitutionReason(val label: String) {
    TACTICAL("Tactical"),
    INJURY("Injury"),
    HALF_TIME("Half-Time"),
    EXTRA_TIME("Extra Time"),
    DISCIPLINE("Discipline"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): SubstitutionReason =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TACTICAL
    }
}

@Keep
@IgnoreExtraProperties
data class TeamPlayerLinkDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val photoUrl: String = "",
    val nationality: String = "",
    val shirtNumber: Long = 0L,
    val position: String = "MID",
    val secondaryPositions: List<String> = emptyList(),
    val squadRole: String = "RESERVE",
    @get:PropertyName("isCaptain")
    @field:PropertyName("isCaptain")
    val isCaptain: Boolean = false,
    @get:PropertyName("isViceCaptain")
    @field:PropertyName("isViceCaptain")
    val isViceCaptain: Boolean = false,
    val active: Boolean = true,
    val joinedDate: String = "",
    val leftDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchLineupDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val tournamentId: String = "",
    val matchId: String = "",
    val teamId: String = "",
    val teamSide: String = "HOME", // HOME or AWAY
    val teamName: String = "",
    val teamShort: String = "",
    val teamColorHex: String = "#00A8FF",
    val coachName: String = "",
    val formation: String = "4-3-3",
    val status: String = LineupStatus.DRAFT.name,
    val captainPlayerId: String = "",
    val viceCaptainPlayerId: String = "",
    val maxSubstitutions: Long = 5L,
    val extraTimeExtraSub: Boolean = true,
    val substitutionsUsed: Long = 0L,
    val substitutionWindowsUsed: Long = 0L,
    val historySummary: List<String> = emptyList(),
    val updatedBy: String = "",
    val publishedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LineupPlayerDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val lineupId: String = "",
    val tournamentId: String = "",
    val matchId: String = "",
    val teamId: String = "",
    val teamSide: String = "HOME",
    val playerId: String = "",
    val globalPlayerId: String = "",
    val fullName: String = "",
    val photoUrl: String = "",
    val nationality: String = "",
    val shirtNumber: Long = 0L,
    val primaryPosition: String = "MID",
    val assignedPosition: String = "CM",
    val role: String = "STARTING_XI", // STARTING_XI or SUBSTITUTE
    val slotIndex: Long = -1L,
    val pitchX: Double = 0.5,
    val pitchY: Double = 0.5,
    @get:PropertyName("isCaptain") @field:PropertyName("isCaptain") val isCaptain: Boolean = false,
    @get:PropertyName("isViceCaptain") @field:PropertyName("isViceCaptain") val isViceCaptain: Boolean = false,
    @get:PropertyName("isOnPitch") @field:PropertyName("isOnPitch") val isOnPitch: Boolean = true,
    val subbedOffMinute: Long = -1L,
    val subbedOnMinute: Long = -1L,
    val minutesPlayed: Long = 0L,
    val yellowCards: Long = 0L,
    val redCards: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchSubstitutionDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val tournamentId: String = "",
    val matchId: String = "",
    val lineupId: String = "",
    val teamId: String = "",
    val teamSide: String = "HOME",
    val teamName: String = "",
    val playerOffId: String = "",
    val playerOffName: String = "",
    val playerOffNumber: Long = 0L,
    val playerOnId: String = "",
    val playerOnName: String = "",
    val playerOnNumber: Long = 0L,
    val minute: Long = 0L,
    val extraMinute: Long = 0L,
    val period: String = "SECOND_HALF",
    val reason: String = SubstitutionReason.TACTICAL.name,
    val notes: String = "",
    @get:PropertyName("isException") @field:PropertyName("isException") val isException: Boolean = false,
    val exceptionReason: String = "",
    val operatorUid: String = "",
    val operatorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/** In-memory editable draft slot used inside the interactive Lineup Builder. */
data class DraftLineupSlot(
    val slotIndex: Int,
    val positionCode: String,
    val label: String,
    val pitchX: Float,
    val pitchY: Float,
    val line: String, // GK, DEF, MID, FWD
    val player: TournamentPlayerDoc? = null,
    val shirtNumberOverride: Int? = null,
    val assignedPositionOverride: String? = null
) {
    val effectivePosition: String get() = assignedPositionOverride?.takeIf { it.isNotBlank() } ?: positionCode
    val effectiveShirtNumber: Int get() = shirtNumberOverride ?: player?.shirtNumber?.toInt() ?: 0
}

/** Editable bench player entry inside the Lineup Builder. */
data class DraftBenchEntry(
    val player: TournamentPlayerDoc,
    val shirtNumberOverride: Int? = null,
    val assignedPositionOverride: String? = null
) {
    val effectiveShirtNumber: Int get() = shirtNumberOverride ?: player.shirtNumber.toInt()
    val effectivePosition: String get() = assignedPositionOverride?.takeIf { it.isNotBlank() } ?: player.position
}
