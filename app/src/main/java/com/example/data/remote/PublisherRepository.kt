package com.example.data.remote

import android.net.Uri
import android.util.Log
import com.example.data.model.ArticleStatus
import com.example.data.model.ContentReviewDoc
import com.example.data.model.NewsArticle
import com.example.data.model.NewsArticleDoc
import com.example.data.model.NewsBookmarkDoc
import com.example.data.model.PlatformNewsDoc
import com.example.data.model.PublishedImageDoc
import com.example.data.model.PublishedVideoDoc
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class PublisherRepository(
    private val firestore: FirebaseFirestore
) {
    private val articles = firestore.collection("newsArticles")
    private val platformNews = firestore.collection("platformNews")
    private val bookmarks = firestore.collection("newsBookmarks")
    private val videos = firestore.collection("publishedVideos")
    private val images = firestore.collection("publishedImages")
    private val reviews = firestore.collection("contentReviews")
    private val auditLogs = firestore.collection("adminAuditLogs")

    fun observePublishedArticles(): Flow<List<NewsArticleDoc>> = callbackFlow {
        val reg = articles
            .whereEqualTo("status", ArticleStatus.PUBLISHED.name)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observePublishedArticles failed", err)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc ->
                        runCatching {
                            doc.toObject(NewsArticleDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?.copy(id = doc.id)
                        }.getOrNull()
                    }
                    .sortedByDescending { (it.publishedAt ?: it.createdAt ?: it.updatedAt)?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    /** Public stream of Super Admin published articles (works in both guest mode and signed-in APKs). */
    fun observePublicPlatformNews(): Flow<List<NewsArticle>> = callbackFlow {
        val reg = platformNews
            .whereEqualTo("status", "PUBLISHED")
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observePublicPlatformNews failed", err)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc ->
                        runCatching {
                            doc.toObject(PlatformNewsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?.copy(id = doc.id)
                        }.getOrNull()
                    }
                    .sortedByDescending { (it.createdAt ?: it.updatedAt)?.seconds ?: 0L }
                    .map { n ->
                        NewsArticle(
                            id = n.id,
                            title = n.title,
                            summary = n.summary,
                            content = n.content,
                            category = n.category,
                            author = n.authorName,
                            dateLabel = n.createdAt?.toDate()?.toString()?.take(10) ?: "Published",
                            accentHex = if (n.featuredFlag) "#00A8FF" else "#38BDF8",
                            isDemo = false
                        )
                    }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeArticlesByAuthor(authorId: String): Flow<List<NewsArticleDoc>> = callbackFlow {
        if (authorId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = articles.whereEqualTo("authorId", authorId)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeArticlesByAuthor failed", err)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc ->
                        runCatching {
                            doc.toObject(NewsArticleDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?.copy(id = doc.id)
                        }.getOrNull()
                    }
                    .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllArticlesForAdmin(): Flow<List<NewsArticleDoc>> = callbackFlow {
        val reg = articles.limit(150)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeAllArticlesForAdmin failed", err)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc ->
                        runCatching {
                            doc.toObject(NewsArticleDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?.copy(id = doc.id)
                        }.getOrNull()
                    }
                    .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeBookmarks(userId: String): Flow<Set<String>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptySet())
            awaitClose {}
            return@callbackFlow
        }
        val reg = bookmarks.whereEqualTo("userId", userId).addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "observeBookmarks failed", err)
                trySend(emptySet())
                return@addSnapshotListener
            }
            trySend(snap?.documents.orEmpty().mapNotNull { it.getString("articleId") }.toSet())
        }
        awaitClose { reg.remove() }
    }

    fun observeVideos(ownerOnlyUid: String? = null): Flow<List<PublishedVideoDoc>> = callbackFlow {
        val q = if (!ownerOnlyUid.isNullOrBlank()) {
            videos.whereEqualTo("ownerId", ownerOnlyUid).limit(50)
        } else {
            videos.whereEqualTo("status", "PUBLISHED").limit(50)
        }
        val reg = q.addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "observeVideos failed", err)
                trySend(emptyList())
                return@addSnapshotListener
            }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(PublishedVideoDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    fun observeImages(ownerOnlyUid: String? = null): Flow<List<PublishedImageDoc>> = callbackFlow {
        val q = if (!ownerOnlyUid.isNullOrBlank()) {
            images.whereEqualTo("ownerId", ownerOnlyUid).limit(60)
        } else {
            images.whereEqualTo("status", "PUBLISHED").limit(60)
        }
        val reg = q.addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "observeImages failed", err)
                trySend(emptyList())
                return@addSnapshotListener
            }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(PublishedImageDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    fun observePendingReviews(): Flow<List<ContentReviewDoc>> = callbackFlow {
        val reg = reviews.orderBy("createdAt", Query.Direction.DESCENDING).limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observePendingReviews failed", err)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(ContentReviewDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    companion object {
        private const val TAG = "PublisherRepository"
    }

    suspend fun saveArticle(
        article: NewsArticleDoc,
        authorUid: String,
        authorName: String,
        targetStatus: ArticleStatus
    ): Result<String> = runCatching {
        require(authorUid.isNotBlank()) { "Sign in required." }
        require(article.title.trim().length >= 3) { "Headline must be at least 3 characters." }
        require(article.content.trim().length >= 10) { "Article content must be at least 10 characters." }

        val ref = if (article.id.isBlank()) articles.document() else articles.document(article.id)
        val payload = hashMapOf<String, Any?>(
            "contentId" to ref.id,
            "title" to article.title.trim().take(160),
            "subtitle" to article.subtitle.trim().take(240),
            "summary" to article.summary.ifBlank { article.subtitle.ifBlank { article.content.take(180) } }.trim().take(300),
            "content" to article.content.trim().take(20000),
            "coverImageUrl" to article.coverImageUrl.trim().take(600),
            "additionalImageUrls" to article.additionalImageUrls.take(8),
            "videoUrl" to article.videoUrl.trim().take(600),
            "category" to article.category.ifBlank { "Breaking News" },
            "countryId" to article.countryId.trim().take(128),
            "countryName" to article.countryName.trim().take(60),
            "competitionId" to article.competitionId.trim().take(128),
            "competitionName" to article.competitionName.trim().take(80),
            "relatedTeamId" to article.relatedTeamId.trim().take(128),
            "relatedTeamName" to article.relatedTeamName.trim().take(80),
            "relatedPlayerId" to article.relatedPlayerId.trim().take(128),
            "relatedPlayerName" to article.relatedPlayerName.trim().take(80),
            "tags" to article.tags.take(12),
            "authorId" to authorUid,
            "authorName" to authorName.ifBlank { "SG Publisher" }.take(80),
            "status" to targetStatus.name,
            "language" to article.language.ifBlank { "en" },
            "featuredFlag" to article.featuredFlag,
            "scheduledAt" to article.scheduledAt,
            "publishedAt" to if (targetStatus == ArticleStatus.PUBLISHED) FieldValue.serverTimestamp() else article.publishedAt,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (article.id.isBlank()) {
            payload["viewsCount"] = 0L
            payload["bookmarksCount"] = 0L
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            ref.update(payload).await()
        }

        if (targetStatus == ArticleStatus.PENDING_REVIEW) {
            reviews.add(
                mapOf(
                    "articleId" to ref.id,
                    "articleTitle" to article.title.trim().take(160),
                    "authorId" to authorUid,
                    "authorName" to authorName.take(80),
                    "status" to "PENDING_REVIEW",
                    "reason" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        logAudit(authorUid, authorName, "ARTICLE_${targetStatus.name}", ref.id, article.title)
        ref.id
    }

    suspend fun reviewArticle(
        articleId: String,
        articleTitle: String,
        reviewerUid: String,
        reviewerName: String,
        approve: Boolean,
        reason: String = "",
        feature: Boolean = false
    ): Result<Unit> = runCatching {
        val nextStatus = if (approve) ArticleStatus.PUBLISHED else ArticleStatus.REJECTED
        val updates = hashMapOf<String, Any?>(
            "status" to nextStatus.name,
            "reviewedBy" to reviewerUid,
            "rejectionReason" to if (approve) "" else reason.trim().take(500),
            "featuredFlag" to if (approve) feature else false,
            "publishedAt" to if (approve) FieldValue.serverTimestamp() else null,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        articles.document(articleId).update(updates).await()
        reviews.add(
            mapOf(
                "articleId" to articleId,
                "articleTitle" to articleTitle.take(160),
                "authorId" to reviewerUid,
                "reviewerId" to reviewerUid,
                "reviewerName" to reviewerName.take(80),
                "status" to if (approve) "APPROVED" else "REJECTED",
                "reason" to reason.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(reviewerUid, reviewerName, if (approve) "ARTICLE_APPROVED" else "ARTICLE_REJECTED", articleId, reason.ifBlank { articleTitle })
    }

    suspend fun setArticleStatus(articleId: String, actorUid: String, actorName: String, status: ArticleStatus): Result<Unit> = runCatching {
        articles.document(articleId).update(
            mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        logAudit(actorUid, actorName, "ARTICLE_STATUS_${status.name}", articleId, status.label)
    }

    suspend fun toggleBookmark(userId: String, article: NewsArticleDoc, isBookmarked: Boolean): Result<Unit> = runCatching {
        val docId = "${userId}_${article.id}"
        if (isBookmarked) {
            bookmarks.document(docId).delete().await()
        } else {
            bookmarks.document(docId).set(
                NewsBookmarkDoc(
                    id = docId,
                    userId = userId,
                    articleId = article.id,
                    title = article.title,
                    category = article.category,
                    coverImageUrl = article.coverImageUrl
                ).let {
                    mapOf(
                        "userId" to userId,
                        "articleId" to article.id,
                        "title" to article.title.take(160),
                        "category" to article.category,
                        "coverImageUrl" to article.coverImageUrl,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                }
            ).await()
            runCatching {
                articles.document(article.id).update(
                    mapOf("bookmarksCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        }
    }

    suspend fun incrementArticleView(articleId: String) {
        runCatching {
            articles.document(articleId).update(
                mapOf("viewsCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun uploadImageMedia(
        ownerUid: String,
        ownerName: String,
        title: String,
        caption: String,
        category: String,
        uri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = runCatching {
        val ref = FirebaseStorage.getInstance().reference
            .child("publisher_images/$ownerUid/${System.currentTimeMillis()}.jpg")
        val task = ref.putFile(uri)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0L) onProgress(snap.bytesTransferred.toFloat() / snap.totalByteCount)
        }
        task.await()
        val url = ref.downloadUrl.await().toString()
        images.add(
            mapOf(
                "ownerId" to ownerUid,
                "ownerName" to ownerName.take(80),
                "title" to title.ifBlank { "Editorial Photo" }.take(120),
                "caption" to caption.take(300),
                "imageUrl" to url,
                "category" to category.ifBlank { "Editorial" },
                "status" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        url
    }

    suspend fun addVideoByUrlOrUri(
        ownerUid: String,
        ownerName: String,
        title: String,
        description: String,
        category: String,
        videoUrl: String,
        thumbnailUrl: String
    ): Result<Unit> = runCatching {
        require(videoUrl.startsWith("https://")) { "Video URL must start with https://" }
        videos.add(
            mapOf(
                "ownerId" to ownerUid,
                "ownerName" to ownerName.take(80),
                "title" to title.ifBlank { "Football Highlight" }.take(120),
                "description" to description.take(400),
                "videoUrl" to videoUrl.trim().take(600),
                "thumbnailUrl" to thumbnailUrl.trim().take(600),
                "category" to category.ifBlank { "Highlights" },
                "status" to "PUBLISHED",
                "viewsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun logAudit(actorUid: String, actorName: String, action: String, entityId: String, details: String) {
        runCatching {
            auditLogs.add(
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to actorName.take(80),
                    "action" to action,
                    "entityId" to entityId,
                    "details" to details.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
