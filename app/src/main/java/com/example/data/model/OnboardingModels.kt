package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Global country registry entry stored in `/countries/{countryId}`.
 * Only ACTIVE records appear inside user onboarding and public selectors.
 */
@Keep
@IgnoreExtraProperties
data class CountryDoc(
    @DocumentId val id: String = "",
    val countryId: String = "",
    val name: String = "",
    val officialName: String = "",
    val countryCode: String = "",
    val fifaCode: String = "",
    val flagUrl: String = "",
    val associationLogoUrl: String = "",
    val status: String = "ACTIVE",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveId: String get() = id.ifBlank { countryId }
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
}

/**
 * User personalization & onboarding state stored in `/userPreferences/{userId}`.
 * Stores references by ID only — never copies team or player documents.
 */
@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val favoriteCountryIds: List<String> = emptyList(),
    val favoriteTeamIds: List<String> = emptyList(),
    val favoritePlayerIds: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val onboardingSkipped: Boolean = false,
    val onboardingStep: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val MAX_FAVORITE_COUNTRIES = 3
    }
}

enum class TeamType(val label: String) {
    CLUB("Club"),
    NATIONAL_TEAM("National Team");

    companion object {
        fun fromRaw(raw: String?): TeamType =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.label.equals(raw, ignoreCase = true)
            } ?: CLUB
    }
}
