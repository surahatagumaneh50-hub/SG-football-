package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object PublisherPermissions {
    const val VIEW_DASHBOARD = "publisher.view_dashboard"
    const val CREATE_NEWS = "publisher.create_news"
    const val EDIT_OWN_NEWS = "publisher.edit_own_news"
    const val DELETE_OWN_DRAFTS = "publisher.delete_own_drafts"
    const val UPLOAD_IMAGES = "publisher.upload_images"
    const val UPLOAD_VIDEOS = "publisher.upload_videos"
    const val SUBMIT_FOR_REVIEW = "publisher.submit_for_review"
    const val PUBLISH_DIRECT = "publisher.publish_direct"
    const val SCHEDULE_CONTENT = "publisher.schedule_content"
    const val VIEW_OWN_ANALYTICS = "publisher.view_own_analytics"

    val defaultPermissions: List<String> = listOf(
        VIEW_DASHBOARD,
        CREATE_NEWS,
        EDIT_OWN_NEWS,
        DELETE_OWN_DRAFTS,
        UPLOAD_IMAGES,
        UPLOAD_VIDEOS,
        SUBMIT_FOR_REVIEW,
        VIEW_OWN_ANALYTICS
    )

    val all: List<String> = listOf(
        VIEW_DASHBOARD,
        CREATE_NEWS,
        EDIT_OWN_NEWS,
        DELETE_OWN_DRAFTS,
        UPLOAD_IMAGES,
        UPLOAD_VIDEOS,
        SUBMIT_FOR_REVIEW,
        PUBLISH_DIRECT,
        SCHEDULE_CONTENT,
        VIEW_OWN_ANALYTICS
    )
}

enum class ArticleStatus(val label: String) {
    DRAFT("Draft"),
    PENDING_REVIEW("Pending Review"),
    APPROVED("Approved"),
    SCHEDULED("Scheduled"),
    PUBLISHED("Published"),
    REJECTED("Rejected"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String?): ArticleStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class NewsArticleDoc(
    @DocumentId val id: String = "",
    val contentId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val summary: String = "",
    val content: String = "",
    val coverImageUrl: String = "",
    val additionalImageUrls: List<String> = emptyList(),
    val videoUrl: String = "",
    val category: String = "Breaking News",
    val countryId: String = "",
    val countryName: String = "",
    val competitionId: String = "",
    val competitionName: String = "",
    val relatedTeamId: String = "",
    val relatedTeamName: String = "",
    val relatedPlayerId: String = "",
    val relatedPlayerName: String = "",
    val tags: List<String> = emptyList(),
    val authorId: String = "",
    val authorName: String = "",
    val status: String = ArticleStatus.DRAFT.name,
    val language: String = "en",
    val featuredFlag: Boolean = false,
    val rejectionReason: String = "",
    val reviewedBy: String = "",
    val scheduledAt: Timestamp? = null,
    val publishedAt: Timestamp? = null,
    val viewsCount: Long = 0L,
    val bookmarksCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveId: String get() = contentId.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class NewsBookmarkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val articleId: String = "",
    val title: String = "",
    val category: String = "",
    val coverImageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublishedVideoDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val category: String = "Highlights",
    val durationLabel: String = "",
    val fileSizeBytes: Long = 0L,
    val status: String = "PUBLISHED",
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublishedImageDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val caption: String = "",
    val imageUrl: String = "",
    val category: String = "Editorial",
    val fileSizeBytes: Long = 0L,
    val status: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReviewDoc(
    @DocumentId val id: String = "",
    val articleId: String = "",
    val articleTitle: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val status: String = "PENDING_REVIEW", // PENDING_REVIEW, APPROVED, REJECTED
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object NewsCategories {
    val defaults: List<String> = listOf(
        "Breaking News",
        "Match Reports",
        "Transfers",
        "Tournaments",
        "Player Focus",
        "Tactics",
        "Youth Football",
        "Video Highlights",
        "Opinion"
    )
}
