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
    val managerUids: List<String> = emptyList(),
    val managerName: String = "",
    val name: String = "",
    val shortName: String = "",
    val nickname: String = "",
    val logoUrl: String = "",
    val coverImageUrl: String = "",
    val country: String = "",
    val city: String = "",
    val foundedYear: Long = 0L,
    val category: String = "SENIOR",
    val status: String = "ACTIVE",
    val verified: Boolean = false,
    val description: String = "",
    val clubHistory: String = "",
    val website: String = "",
    val socialLinks: String = "",
    val email: String = "",
    val contact: String = "",
    val stadium: String = "",
    val achievements: List<String> = emptyList(),
    val followerUids: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val primaryColorHex: String = "#00A8FF",
    val secondaryColorHex: String = "#FFFFFF",
    val countryId: String = "",
    val teamType: String = "CLUB",
    val organizationId: String = "",
    val registrationPolicy: String = "APPROVAL_REQUIRED",
    val requireNewsApproval: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
    val isNationalTeam: Boolean get() = teamType.equals("NATIONAL_TEAM", ignoreCase = true)
}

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
    val currentTeamId: String = "",
    val teamName: String = "",
    val fullName: String = "",
    val photoUrl: String = "",
    val nationality: String = "",
    val nationalityCountryId: String = "",
    val position: String = "MID",
    val primaryPosition: String = "",
    val secondaryPosition: String = "",
    val secondaryPositions: List<String> = emptyList(),
    val shirtNumber: Long = 10L,
    val dateOfBirth: String = "",
    val age: Long = 22L,
    val heightCm: Long = 0L,
    val preferredFoot: String = "RIGHT",
    val status: String = "ACTIVE",
    val bio: String = "",
    val biography: String = "",
    val socialLinks: String = "",
    val achievements: List<String> = emptyList(),
    val previousTeams: List<String> = emptyList(),
    val careerAppearances: Long = 0L,
    val careerStarts: Long = 0L,
    val careerMinutesPlayed: Long = 0L,
    val careerGoals: Long = 0L,
    val careerAssists: Long = 0L,
    val careerPenaltyGoals: Long = 0L,
    val careerFreeKickGoals: Long = 0L,
    val careerYellowCards: Long = 0L,
    val careerRedCards: Long = 0L,
    val careerCleanSheets: Long = 0L,
    val careerSaves: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /** Returns the player's most specific primary position (e.g. "CAM"), falling back to legacy bucket. */
    fun effectivePrimaryPosition(): String =
        primaryPosition.trim().uppercase().ifBlank { position.trim().uppercase().ifBlank { "CM" } }

    fun effectiveTeamId(): String = currentTeamId.ifBlank { teamId }

    fun effectiveBiography(): String = biography.ifBlank { bio }

    val isActiveForOnboarding: Boolean
        get() = !status.equals("INACTIVE", ignoreCase = true) &&
            !status.equals("PENDING", ignoreCase = true) &&
            !status.equals("RETIRED", ignoreCase = true)
}
