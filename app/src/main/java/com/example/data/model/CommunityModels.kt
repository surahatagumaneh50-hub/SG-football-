package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PublicProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val fullName: String = "",
    val photoUrl: String = "",
    val countryId: String = "",
    val countryCode: String = "",
    val countryName: String = "",
    val bio: String = "",
    val mainTeamId: String = "",
    val mainTeamName: String = "",
    val mainPlayerId: String = "",
    val mainPlayerName: String = "",
    val profileBgId: String = "stadium_night",
    val favoriteTeamIds: List<String> = emptyList(),
    val favoritePlayerIds: List<String> = emptyList(),
    val displayedBadgeIds: List<String> = emptyList(),
    val isPublicProfile: Boolean = true,
    val showBio: Boolean = true,
    val showFavorites: Boolean = true,
    val showPredictions: Boolean = true,
    val showFantasy: Boolean = true,
    val showAchievements: Boolean = true,
    val level: Long = 1L,
    val xp: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val predictionsCount: Long = 0L,
    val pollsVotedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveUserId: String get() = userId.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class UserFollowDoc(
    @DocumentId val id: String = "",
    val followerUserId: String = "",
    val followerDisplayName: String = "",
    val followerPhotoUrl: String = "",
    val targetUserId: String = "",
    val targetDisplayName: String = "",
    val targetPhotoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBlockDoc(
    @DocumentId val id: String = "",
    val blockerUserId: String = "",
    val blockedUserId: String = "",
    val blockedDisplayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ProfileBackgroundPreset(
    val id: String,
    val name: String,
    val startColorHex: String,
    val endColorHex: String,
    val accentHex: String
)

object ApprovedProfileBackgrounds {
    val all: List<ProfileBackgroundPreset> = listOf(
        ProfileBackgroundPreset("stadium_night", "Stadium Night", "#0A1424", "#062A52", "#00A8FF"),
        ProfileBackgroundPreset("electric_blue", "Electric Pitch", "#071E3D", "#075BCE", "#38BDF8"),
        ProfileBackgroundPreset("champions_gold", "Champions Gold", "#1A160B", "#3B2D08", "#FFC928"),
        ProfileBackgroundPreset("derby_crimson", "Derby Crimson", "#1F0B12", "#471122", "#FF304F"),
        ProfileBackgroundPreset("emerald_turf", "Emerald Turf", "#071E16", "#0D4230", "#00D26A"),
        ProfileBackgroundPreset("midnight_neon", "Midnight Neon", "#0D0E1A", "#251440", "#FF1493")
    )

    fun byId(id: String?): ProfileBackgroundPreset =
        all.firstOrNull { it.id == id } ?: all.first()
}
