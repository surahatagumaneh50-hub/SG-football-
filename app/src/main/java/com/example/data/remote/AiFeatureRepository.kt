package com.example.data.remote

import android.util.Log
import com.example.data.model.AiFeatureDoc
import com.example.data.model.AiFeatureLogDoc
import com.example.data.model.AiFeatureStatus
import com.example.data.model.AiFeatureVersionDoc
import com.example.data.model.AiStudioSettingsDoc
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firestore repository for SG Football AI Feature Builder (AI Studio).
 * Manages `aiFeatures`, immutable `aiFeatureVersions`, immutable `aiFeatureLogs`,
 * and `aiStudioSettings`.
 */
class AiFeatureRepository(private val db: FirebaseFirestore) {

    private val featuresCol get() = db.collection("aiFeatures")
    private val versionsCol get() = db.collection("aiFeatureVersions")
    private val logsCol get() = db.collection("aiFeatureLogs")
    private val settingsDoc get() = db.collection("aiStudioSettings").document("global")

    fun observeAllFeatures(): Flow<List<AiFeatureDoc>> = callbackFlow {
        val reg = featuresCol
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeAllFeatures error: ${err.message}")
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(AiFeatureDoc::class.java)?.copy(id = doc.id) }.getOrNull()
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observePublishedFeatures(): Flow<List<AiFeatureDoc>> = callbackFlow {
        val reg = featuresCol
            .whereEqualTo("status", AiFeatureStatus.PUBLISHED.name)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observePublishedFeatures error: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(AiFeatureDoc::class.java)?.copy(id = doc.id) }.getOrNull()
                }.orEmpty().sortedByDescending { it.publishedAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeVersionsForFeature(featureId: String): Flow<List<AiFeatureVersionDoc>> = callbackFlow {
        if (featureId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = versionsCol
            .whereEqualTo("featureId", featureId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeVersions error: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(AiFeatureVersionDoc::class.java)?.copy(id = doc.id) }.getOrNull()
                }.orEmpty().sortedByDescending { it.versionNumber }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeActivityLogs(): Flow<List<AiFeatureLogDoc>> = callbackFlow {
        val reg = logsCol
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(120)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeActivityLogs error: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(AiFeatureLogDoc::class.java)?.copy(id = doc.id) }.getOrNull()
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeSettings(): Flow<AiStudioSettingsDoc> = callbackFlow {
        val reg = settingsDoc.addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "observeSettings error: ${err.message}")
                trySend(AiStudioSettingsDoc())
                return@addSnapshotListener
            }
            val parsed = snap?.toObject(AiStudioSettingsDoc::class.java) ?: AiStudioSettingsDoc()
            trySend(parsed)
        }
        awaitClose { reg.remove() }
    }

    suspend fun saveFeature(
        feature: AiFeatureDoc,
        actorUid: String,
        actorName: String,
        changeDescription: String,
        actionLabel: String = "SAVE_DRAFT",
        createSnapshot: Boolean = true
    ): Result<String> = runCatching {
        val isNew = feature.id.isBlank()
        val id = feature.id.ifBlank { "aif_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val versionNum = feature.version.coerceAtLeast(1L)
        val configMap = hashMapOf(
            "iconName" to feature.configuration.iconName,
            "primaryColorHex" to feature.configuration.primaryColorHex,
            "secondaryColorHex" to feature.configuration.secondaryColorHex,
            "backgroundHex" to feature.configuration.backgroundHex,
            "visibility" to feature.configuration.visibility,
            "startDate" to feature.configuration.startDate,
            "endDate" to feature.configuration.endDate,
            "targetTournamentIds" to feature.configuration.targetTournamentIds,
            "targetOrgIds" to feature.configuration.targetOrgIds,
            "targetMatchIds" to feature.configuration.targetMatchIds,
            "targetCountries" to feature.configuration.targetCountries,
            "selectedUserIds" to feature.configuration.selectedUserIds,
            "displayTargets" to feature.configuration.displayTargets,
            "publishMode" to feature.configuration.publishMode,
            "scheduledAtLabel" to feature.configuration.scheduledAtLabel,
            "enabled" to feature.configuration.enabled
        )

        if (isNew) {
            val payload = hashMapOf(
                "featureId" to id,
                "name" to feature.name.trim().take(100),
                "description" to feature.description.trim().take(600),
                "prompt" to feature.prompt.trim().take(4000),
                "generatedFiles" to feature.generatedFiles.take(58000),
                "featureType" to feature.featureType,
                "configuration" to configMap,
                "status" to feature.status,
                "version" to versionNum,
                "createdBy" to actorUid,
                "createdByName" to actorName.ifBlank { "Admin" },
                "lastTestPassed" to feature.lastTestPassed,
                "lastTestSummary" to feature.lastTestSummary,
                "targetMatchId" to feature.targetMatchId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            featuresCol.document(id).set(payload).await()
        } else {
            val updateMap = hashMapOf<String, Any>(
                "name" to feature.name.trim().take(100),
                "description" to feature.description.trim().take(600),
                "prompt" to feature.prompt.trim().take(4000),
                "generatedFiles" to feature.generatedFiles.take(58000),
                "featureType" to feature.featureType,
                "configuration" to configMap,
                "status" to feature.status,
                "version" to versionNum,
                "lastTestPassed" to feature.lastTestPassed,
                "lastTestSummary" to feature.lastTestSummary,
                "targetMatchId" to feature.targetMatchId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (feature.status == AiFeatureStatus.PUBLISHED.name) {
                updateMap["publishedAt"] = FieldValue.serverTimestamp()
            }
            featuresCol.document(id).update(updateMap).await()
        }

        if (createSnapshot && feature.generatedFiles.isNotBlank()) {
            val versionId = "ver_${id}_${versionNum}_${UUID.randomUUID().toString().take(6)}"
            versionsCol.document(versionId).set(
                hashMapOf(
                    "versionId" to versionId,
                    "featureId" to id,
                    "versionNumber" to versionNum,
                    "sourceSnapshot" to feature.generatedFiles.take(58000),
                    "changeDescription" to changeDescription.take(300),
                    "createdBy" to actorUid,
                    "createdByName" to actorName.ifBlank { "Admin" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        logAction(id, feature.name, actionLabel, actorUid, actorName, "SUCCESS", changeDescription)
        id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "saveFeature failed", e)
    }

    suspend fun updateStatus(
        feature: AiFeatureDoc,
        newStatus: AiFeatureStatus,
        actorUid: String,
        actorName: String,
        enabledFlag: Boolean? = null,
        details: String = ""
    ): Result<Unit> = runCatching {
        val updates = hashMapOf<String, Any>(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == AiFeatureStatus.PUBLISHED) {
            updates["publishedAt"] = FieldValue.serverTimestamp()
            updates["configuration.enabled"] = true
        } else if (enabledFlag != null) {
            updates["configuration.enabled"] = enabledFlag
        }
        featuresCol.document(feature.effectiveId).update(updates).await()
        logAction(
            feature.effectiveId,
            feature.name,
            newStatus.name,
            actorUid,
            actorName,
            "SUCCESS",
            details.ifBlank { "Status changed to ${newStatus.label}" }
        )
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "updateStatus failed", e)
    }

    suspend fun rollbackToVersion(
        feature: AiFeatureDoc,
        version: AiFeatureVersionDoc,
        actorUid: String,
        actorName: String
    ): Result<Long> = runCatching {
        val newVersion = feature.version + 1L
        featuresCol.document(feature.effectiveId).update(
            hashMapOf<String, Any>(
                "generatedFiles" to version.sourceSnapshot.take(58000),
                "version" to newVersion,
                "status" to AiFeatureStatus.READY_FOR_REVIEW.name,
                "lastTestPassed" to false,
                "lastTestSummary" to "Rolled back to v${version.versionNumber}. Re-run tests before publishing.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val snapId = "ver_${feature.effectiveId}_${newVersion}_${UUID.randomUUID().toString().take(6)}"
        versionsCol.document(snapId).set(
            hashMapOf(
                "versionId" to snapId,
                "featureId" to feature.effectiveId,
                "versionNumber" to newVersion,
                "sourceSnapshot" to version.sourceSnapshot.take(58000),
                "changeDescription" to "Rollback to v${version.versionNumber}",
                "createdBy" to actorUid,
                "createdByName" to actorName.ifBlank { "Admin" },
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAction(
            feature.effectiveId,
            feature.name,
            "ROLLBACK",
            actorUid,
            actorName,
            "SUCCESS",
            "Rolled back to v${version.versionNumber} (saved as v$newVersion)"
        )
        newVersion
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "rollbackToVersion failed", e)
    }

    suspend fun deleteFeature(
        feature: AiFeatureDoc,
        actorUid: String,
        actorName: String
    ): Result<Unit> = runCatching {
        featuresCol.document(feature.effectiveId).delete().await()
        logAction(feature.effectiveId, feature.name, "DELETE", actorUid, actorName, "SUCCESS", "Deleted feature ${feature.name}")
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "deleteFeature failed", e)
    }

    suspend fun saveSettings(
        settings: AiStudioSettingsDoc,
        actorUid: String,
        actorName: String
    ): Result<Unit> = runCatching {
        settingsDoc.set(
            hashMapOf(
                "aiStudioEnabled" to settings.aiStudioEnabled,
                "defaultModelLabel" to settings.defaultModelLabel,
                "requireTestPassBeforePublish" to settings.requireTestPassBeforePublish,
                "allowSpecialMatchThemes" to settings.allowSpecialMatchThemes,
                "allowScheduledPublishing" to settings.allowScheduledPublishing,
                "maxRevisionsPerFeature" to settings.maxRevisionsPerFeature.coerceIn(5L, 100L),
                "restrictedToSuperAdmin" to settings.restrictedToSuperAdmin,
                "autoSnapshotOnSave" to settings.autoSnapshotOnSave,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAction("global", "AI Studio Settings", "SETTINGS_UPDATE", actorUid, actorName, "SUCCESS", "Updated AI Studio configuration")
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "saveSettings failed", e)
    }

    suspend fun logAction(
        featureId: String,
        featureName: String,
        action: String,
        actorUid: String,
        actorName: String,
        result: String,
        details: String
    ) {
        if (actorUid.isBlank()) return
        runCatching {
            val id = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            logsCol.document(id).set(
                hashMapOf(
                    "logId" to id,
                    "featureId" to featureId.take(128),
                    "featureName" to featureName.take(100),
                    "action" to action.take(40),
                    "performedBy" to actorUid,
                    "performedByName" to actorName.ifBlank { "Admin" }.take(80),
                    "result" to result.take(20),
                    "details" to details.take(400),
                    "timestamp" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.w(TAG, "logAction skipped: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "AiFeatureRepository"
    }
}
