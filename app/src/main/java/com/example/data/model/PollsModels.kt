package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PollType(val label: String) {
    TWO_OPTION("Two-Option"),
    MULTIPLE_CHOICE("Multiple Choice"),
    BEST_PLAYER("Best Player"),
    TEAM_COMPARISON("Team Comparison"),
    PLAYER_COMPARISON("Player Comparison");

    companion object {
        fun fromRaw(raw: String?): PollType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MULTIPLE_CHOICE
    }
}

enum class PollStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    PUBLISHED("Published"),
    CLOSED("Closed"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String?): PollStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class PollOption(
    val optionId: String = "",
    val label: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val teamId: String = "",
    val playerId: String = ""
)

@Keep
@IgnoreExtraProperties
data class PollDoc(
    @DocumentId val id: String = "",
    val question: String = "",
    val description: String = "",
    val pollType: String = PollType.MULTIPLE_CHOICE.name,
    val status: String = PollStatus.PUBLISHED.name,
    val options: List<PollOption> = emptyList(),
    val optionVotes: Map<String, Long> = emptyMap(),
    val totalVotes: Long = 0L,
    val isFeatured: Boolean = false,
    val isDaily: Boolean = false,
    val countryId: String = "",
    val countryName: String = "",
    val competitionId: String = "",
    val competitionName: String = "",
    val relatedTeamId: String = "",
    val relatedTeamName: String = "",
    val relatedPlayerId: String = "",
    val relatedPlayerName: String = "",
    val startAt: Timestamp? = null,
    val closingAt: Timestamp? = null,
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isOpenForVoting: Boolean
        get() {
            if (!status.equals(PollStatus.PUBLISHED.name, ignoreCase = true)) return false
            val nowMs = System.currentTimeMillis()
            val closeMs = closingAt?.toDate()?.time
            if (closeMs != null && nowMs > closeMs) return false
            return true
        }
}

@Keep
@IgnoreExtraProperties
data class PollVoteDoc(
    @DocumentId val id: String = "",
    val pollId: String = "",
    val userId: String = "",
    val optionId: String = "",
    val optionLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
