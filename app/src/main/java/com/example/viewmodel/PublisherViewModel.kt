package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ArticleStatus
import com.example.data.model.ContentReviewDoc
import com.example.data.model.NewsArticle
import com.example.data.model.NewsArticleDoc
import com.example.data.model.PublishedImageDoc
import com.example.data.model.PublishedVideoDoc
import com.example.data.remote.PublisherRepository
import com.example.data.remote.XpRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PublisherViewModel(
    private val publisherRepo: PublisherRepository,
    private val xpRepo: XpRepository,
    private val currentUserId: String,
    private val currentUserName: String,
    private val currentUserPhoto: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    val publishedArticles: StateFlow<List<NewsArticleDoc>> =
        publisherRepo.observePublishedArticles()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val publicPlatformNews: StateFlow<List<NewsArticle>> =
        publisherRepo.observePublicPlatformNews()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myArticles: StateFlow<List<NewsArticleDoc>> =
        (if (currentUserId.isNotBlank()) publisherRepo.observeArticlesByAuthor(currentUserId) else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allAdminArticles: StateFlow<List<NewsArticleDoc>> =
        (if (currentUserId.isNotBlank()) publisherRepo.observeAllArticlesForAdmin() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarkedArticleIds: StateFlow<Set<String>> =
        (if (currentUserId.isNotBlank()) publisherRepo.observeBookmarks(currentUserId) else flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val myVideos: StateFlow<List<PublishedVideoDoc>> =
        (if (currentUserId.isNotBlank()) publisherRepo.observeVideos(currentUserId) else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val publicVideos: StateFlow<List<PublishedVideoDoc>> =
        publisherRepo.observeVideos(null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myImages: StateFlow<List<PublishedImageDoc>> =
        (if (currentUserId.isNotBlank()) publisherRepo.observeImages(currentUserId) else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val contentReviews: StateFlow<List<ContentReviewDoc>> =
        (if (currentUserId.isNotBlank()) publisherRepo.observePendingReviews() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun saveArticle(article: NewsArticleDoc, targetStatus: ArticleStatus, coverUri: Uri? = null) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in required."
            return
        }
        viewModelScope.launch {
            var coverUrl = article.coverImageUrl
            if (coverUri != null) {
                _uploadProgress.value = 0.05f
                publisherRepo.uploadImageMedia(
                    ownerUid = currentUserId,
                    ownerName = currentUserName,
                    title = article.title.take(80),
                    caption = "Cover image",
                    category = article.category,
                    uri = coverUri,
                    onProgress = { _uploadProgress.value = it }
                ).onSuccess { coverUrl = it }
                    .onFailure { _statusMessage.value = "Cover upload failed: ${it.message}" }
                _uploadProgress.value = 0f
            }

            publisherRepo.saveArticle(
                article = article.copy(coverImageUrl = coverUrl),
                authorUid = currentUserId,
                authorName = currentUserName,
                targetStatus = targetStatus
            ).onSuccess { id ->
                _statusMessage.value = when (targetStatus) {
                    ArticleStatus.DRAFT -> "Saved as draft."
                    ArticleStatus.PENDING_REVIEW -> "Submitted for Super Admin approval!"
                    ArticleStatus.SCHEDULED -> "Article scheduled."
                    ArticleStatus.PUBLISHED -> "Article published live!"
                    else -> "Article updated (${targetStatus.label})."
                }
                if (targetStatus == ArticleStatus.PUBLISHED) {
                    xpRepo.awardXpOnce(
                        userId = currentUserId,
                        displayName = currentUserName,
                        countryCode = "",
                        photoUrl = currentUserPhoto,
                        eventType = "NEWS_PUBLISHED",
                        entityId = id,
                        xpAmount = 40L,
                        description = "Published football article: ${article.title.take(50)}"
                    )
                }
            }.onFailure { _statusMessage.value = it.message }
        }
    }

    fun reviewArticle(article: NewsArticleDoc, approve: Boolean, reason: String = "", feature: Boolean = false) {
        viewModelScope.launch {
            publisherRepo.reviewArticle(
                articleId = article.id,
                articleTitle = article.title,
                reviewerUid = currentUserId,
                reviewerName = currentUserName,
                approve = approve,
                reason = reason,
                feature = feature
            ).onSuccess {
                _statusMessage.value = if (approve) "Article approved & published!" else "Article rejected."
            }.onFailure { _statusMessage.value = it.message }
        }
    }

    fun setArticleStatus(articleId: String, status: ArticleStatus) {
        viewModelScope.launch {
            publisherRepo.setArticleStatus(articleId, currentUserId, currentUserName, status)
                .onSuccess { _statusMessage.value = "Article set to ${status.label}" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun toggleBookmark(article: NewsArticleDoc) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to bookmark articles."
            return
        }
        val isBookmarked = article.id in bookmarkedArticleIds.value
        viewModelScope.launch {
            publisherRepo.toggleBookmark(currentUserId, article, isBookmarked)
                .onSuccess { _statusMessage.value = if (isBookmarked) "Removed bookmark" else "Saved to bookmarks" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun recordArticleView(articleId: String) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch { publisherRepo.incrementArticleView(articleId) }
    }

    fun uploadEditorialImage(title: String, caption: String, category: String, uri: Uri) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            _uploadProgress.value = 0.05f
            publisherRepo.uploadImageMedia(
                ownerUid = currentUserId,
                ownerName = currentUserName,
                title = title,
                caption = caption,
                category = category,
                uri = uri,
                onProgress = { _uploadProgress.value = it }
            ).onSuccess {
                _statusMessage.value = "Image uploaded to Publisher library!"
            }.onFailure {
                _statusMessage.value = "Upload failed: ${it.message}"
            }
            _uploadProgress.value = 0f
        }
    }

    fun addVideo(title: String, description: String, category: String, videoUrl: String, thumbnailUrl: String) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            publisherRepo.addVideoByUrlOrUri(
                ownerUid = currentUserId,
                ownerName = currentUserName,
                title = title,
                description = description,
                category = category,
                videoUrl = videoUrl,
                thumbnailUrl = thumbnailUrl
            ).onSuccess {
                _statusMessage.value = "Video added to Publisher library!"
            }.onFailure { _statusMessage.value = it.message }
        }
    }
}
