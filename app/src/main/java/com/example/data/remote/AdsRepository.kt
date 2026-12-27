package com.example.data.remote

import android.net.Uri
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdMediaType
import com.example.data.model.SgAdPlacement
import com.example.data.model.SgAdStatus
import com.example.data.model.SgAdType
import com.example.data.model.SgBannerSize
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Self-hosted SG Football Ads Repository backed by Firestore (`platformAds`)
 * and Firebase Storage (`sg_football/ads/...`).
 */
class AdsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = Firebase.storage
) {
    private val adsCol get() = db.collection("platformAds")

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to manage platform ads.")

    private fun actorName(): String =
        auth.currentUser?.displayName?.take(80)?.ifBlank { auth.currentUser?.email?.substringBefore('@') ?: "Admin" }
            ?: "Admin"

    fun observeAllAdsForAdmin(): Flow<List<PlatformAdDoc>> =
        adsCol.snapshots()
            .map { snap ->
                snap.toObjects(PlatformAdDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<PlatformAdDoc> { it.status == SgAdStatus.ACTIVE.name }
                            .thenByDescending { it.priority }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                    )
            }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeActiveAds(): Flow<List<PlatformAdDoc>> =
        adsCol.whereEqualTo("status", SgAdStatus.ACTIVE.name)
            .snapshots()
            .map { snap ->
                snap.toObjects(PlatformAdDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<PlatformAdDoc> { it.priority }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                    )
            }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }

    suspend fun uploadAdMedia(localUri: Uri, isVideo: Boolean): Result<String> {
        return try {
            requireUid()
            val ext = if (isVideo) "mp4" else "jpg"
            val folder = if (isVideo) "videos" else "images"
            val ref = storage.reference.child("sg_football/ads/$folder/ad_${System.currentTimeMillis()}.$ext")
            ref.putFile(localUri).await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveAd(
        existing: PlatformAdDoc?,
        title: String,
        headline: String,
        description: String,
        advertiserName: String,
        adType: SgAdType,
        bannerSize: SgBannerSize,
        customWidthDp: Int,
        customHeightDp: Int,
        mediaType: SgAdMediaType,
        mediaUrl: String,
        thumbnailUrl: String,
        ctaText: String,
        targetUrl: String,
        placement: SgAdPlacement,
        status: SgAdStatus,
        priority: Int
    ): Result<String> {
        return try {
            val uid = requireUid()
            val cleanTitle = title.trim().take(120)
            if (cleanTitle.length < 2) {
                return Result.failure(IllegalArgumentException("Ad title must be at least 2 characters."))
            }
            val cleanMedia = mediaUrl.trim().take(600)
            if (cleanMedia.isNotBlank() && !cleanMedia.startsWith("https://")) {
                return Result.failure(IllegalArgumentException("Media URL must start with https://"))
            }
            val cleanTarget = targetUrl.trim().take(600)
            if (cleanTarget.isNotBlank() && !cleanTarget.startsWith("https://")) {
                return Result.failure(IllegalArgumentException("Target link must start with https://"))
            }
            val cleanThumb = thumbnailUrl.trim().take(600)
            if (cleanThumb.isNotBlank() && !cleanThumb.startsWith("https://")) {
                return Result.failure(IllegalArgumentException("Thumbnail URL must start with https://"))
            }

            val ref = if (existing != null && existing.id.isNotBlank()) {
                adsCol.document(existing.id)
            } else {
                adsCol.document()
            }

            val payload = hashMapOf<String, Any>(
                "title" to cleanTitle,
                "headline" to headline.trim().ifBlank { cleanTitle }.take(120),
                "description" to description.trim().take(400),
                "advertiserName" to advertiserName.trim().ifBlank { "SG Football" }.take(80),
                "adType" to adType.name,
                "bannerSize" to bannerSize.name,
                "customWidthDp" to customWidthDp.coerceIn(100, 1200),
                "customHeightDp" to customHeightDp.coerceIn(40, 600),
                "mediaType" to mediaType.name,
                "mediaUrl" to cleanMedia,
                "thumbnailUrl" to cleanThumb,
                "ctaText" to ctaText.trim().ifBlank { "Learn More" }.take(40),
                "targetUrl" to cleanTarget,
                "placement" to placement.name,
                "status" to status.name,
                "priority" to priority.coerceIn(1, 100),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existing == null || existing.id.isBlank()) {
                payload["impressions"] = 0L
                payload["clicks"] = 0L
                payload["createdBy"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
                writeAudit("AD_CREATED", ref.id, "", "${adType.label} · ${bannerSize.label} · $cleanTitle")
            } else {
                ref.update(payload).await()
                writeAudit("AD_UPDATED", ref.id, existing.status, "${adType.label} · ${status.name} · $cleanTitle")
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existing == null) OperationType.CREATE else OperationType.UPDATE, "platformAds")
            Result.failure(e)
        }
    }

    suspend fun setAdStatus(ad: PlatformAdDoc, status: SgAdStatus): Result<Unit> {
        return try {
            requireUid()
            adsCol.document(ad.id).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("AD_STATUS_CHANGED", ad.id, ad.status, status.name)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "platformAds/${ad.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteAd(ad: PlatformAdDoc): Result<Unit> {
        return try {
            requireUid()
            adsCol.document(ad.id).delete().await()
            writeAudit("AD_DELETED", ad.id, ad.title, "DELETED")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "platformAds/${ad.id}")
            Result.failure(e)
        }
    }

    suspend fun trackImpression(adId: String) {
        if (adId.isBlank() || auth.currentUser == null) return
        runCatching {
            adsCol.document(adId).update(
                mapOf(
                    "impressions" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun trackClick(adId: String) {
        if (adId.isBlank() || auth.currentUser == null) return
        runCatching {
            adsCol.document(adId).update(
                mapOf(
                    "clicks" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun writeAudit(action: String, adId: String, prev: String, next: String) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            db.collection("platformAuditLogs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to (auth.currentUser?.email ?: ""),
                    "actorName" to actorName(),
                    "action" to action.take(80),
                    "entityType" to "AD",
                    "entityId" to adId.take(128),
                    "previousValue" to prev.take(500),
                    "newValue" to next.take(500),
                    "reason" to "Ads Manager action",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
