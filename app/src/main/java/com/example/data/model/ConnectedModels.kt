package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TournamentPermission(val label: String) {
    MANAGE_TEAMS("Manage Teams"),
    MANAGE_PLAYERS("Manage Players"),
    MANAGE_FIXTURES("Manage Fixtures"),
    MANAGE_MATCHES("Manage Matches"),
    UPDATE_SCORES("Update Scores"),
    REGISTER_GOALS("Register Goals"),
    MANAGE_PENALTIES("Manage Penalties"),
    MANAGE_STANDINGS("Manage Standings"),
    MANAGE_STATISTICS("Manage Statistics"),
    UPLOAD_MEDIA("Upload Media"),
    PUBLISH_NEWS("Publish News");

    companion object {
        val ALL_NAMES: List<String> = entries.map { it.name }
    }
}

enum class SquadRole(val label: String) {
    STARTING_XI("Starting XI"),
    SUBSTITUTE("Substitute"),
    RESERVE("Reserve");

    companion object {
        fun fromRaw(raw: String?): SquadRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RESERVE
    }
}

enum class EligibilityStatus(val label: String) {
    ELIGIBLE("Eligible"),
    PENDING("Pending"),
    SUSPENDED("Suspended"),
    INJURED("Injured");

    companion object {
        fun fromRaw(raw: String?): EligibilityStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ELIGIBLE
    }
}

enum class RegistrationStatus(val label: String) {
    APPROVED("Approved"),
    PENDING("Pending"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): RegistrationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: APPROVED
    }
}

/**
 * Global reusable team profile stored in `/teams/{globalTeamId}`.
 * Can participate in multiple tournaments simultaneously without duplication.
 */
@Keep
@IgnoreExtraProperties
data class GlobalTeamDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val managerUid: String = "",
    val managerName: String = "",
    val name: String = "",
    val shortName: String = "",
    val logoUrl: String = "",
    val country: String = "",
    val city: String = "",
    val description: String = "",
    val email: String = "",
    val contact: String = "",
    val stadium: String = "",
    val primaryColorHex: String = "#00A8FF",
    val secondaryColorHex: String = "#FFFFFF",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Global reusable player profile stored in `/players/{globalPlayerId}`.
 * Career statistics live here, independent of per-tournament squad statistics.
 */
@Keep
@IgnoreExtraProperties
data class GlobalPlayerDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val fullName: String = "",
    val photoUrl: String = "",
    val nationality: String = "",
    val position: String = "MID",
    val shirtNumber: Long = 10L,
    val dateOfBirth: String = "",
    val age: Long = 22L,
    val bio: String = "",
    val careerAppearances: Long = 0L,
    val careerGoals: Long = 0L,
    val careerAssists: Long = 0L,
    val careerYellowCards: Long = 0L,
    val careerRedCards: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
