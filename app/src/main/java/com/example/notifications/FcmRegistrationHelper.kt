package com.example.notifications

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.R
import com.example.data.local.LocalAppPreferences
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import java.security.MessageDigest

/**
 * Manages real Firebase Cloud Messaging (FCM) device token registration and topic subscriptions.
 * Tokens are stored owner-isolated at users/{uid}/fcmTokens/{tokenHash} without logging raw tokens.
 */
object FcmRegistrationHelper {
    private const val TAG = "FcmRegistrationHelper"
    private const val PREFS_NAME = "sg_fcm_state"
    private const val KEY_SYNCED = "token_synced"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"

    const val TOPIC_ALL = "sg_football_all"
    const val TOPIC_GOALS = "sg_goals"
    const val TOPIC_CARDS = "sg_cards"
    const val TOPIC_SUBSTITUTIONS = "sg_substitutions"
    const val TOPIC_KICKOFF = "sg_kickoff"
    const val TOPIC_TOURNAMENTS = "sg_tournaments"
    const val TOPIC_NEWS = "sg_news"

    fun isTokenSynced(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SYNCED, false)
    }

    private fun markSynced(context: Context, synced: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SYNCED, synced)
            .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
            .apply()
    }

    private fun tokenDocId(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    private fun isSafeTopicSegment(raw: String): Boolean {
        return raw.isNotBlank() && raw.length <= 64 && raw.all { it.isLetterOrDigit() || it == '_' || it == '-' }
    }

    fun syncFcmTokenAndTopics(
        context: Context,
        prefs: LocalAppPreferences,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull()
        if (messaging == null) {
            markSynced(appContext, false)
            onComplete?.invoke(false)
            return
        }

        val masterEnabled = prefs.notificationsEnabled && SgNotificationManager.hasNotificationPermission(appContext)
        updateTopicSubscription(messaging, TOPIC_ALL, masterEnabled)
        updateTopicSubscription(messaging, TOPIC_GOALS, masterEnabled && prefs.notifyGoals)
        updateTopicSubscription(messaging, TOPIC_CARDS, masterEnabled && prefs.notifyCards)
        updateTopicSubscription(messaging, TOPIC_SUBSTITUTIONS, masterEnabled && prefs.notifySubstitutions)
        updateTopicSubscription(messaging, TOPIC_KICKOFF, masterEnabled && prefs.notifyKickoff)
        updateTopicSubscription(messaging, TOPIC_TOURNAMENTS, masterEnabled && prefs.notifyTournaments)
        updateTopicSubscription(messaging, TOPIC_NEWS, masterEnabled && prefs.notifyNews)

        if (masterEnabled) {
            prefs.favoriteTeamIds.filter(::isSafeTopicSegment).take(10).forEach { teamId ->
                updateTopicSubscription(messaging, "sg_team_$teamId", true)
            }
            prefs.favoriteLeagueIds.filter(::isSafeTopicSegment).take(10).forEach { leagueId ->
                updateTopicSubscription(messaging, "sg_league_$leagueId", true)
            }
        }

        messaging.token
            .addOnSuccessListener { token ->
                if (token.isNullOrBlank()) {
                    markSynced(appContext, false)
                    onComplete?.invoke(false)
                    return@addOnSuccessListener
                }
                persistTokenIfSignedIn(appContext, token, masterEnabled) { saved ->
                    markSynced(appContext, saved || masterEnabled)
                    onComplete?.invoke(true)
                }
            }
            .addOnFailureListener { err ->
                Log.w(TAG, "FCM token retrieval failed", err)
                markSynced(appContext, false)
                onComplete?.invoke(false)
            }
    }

    fun syncNewTokenIfSignedIn(context: Context, token: String) {
        if (token.isBlank()) return
        val appContext = context.applicationContext
        val hasPerm = SgNotificationManager.hasNotificationPermission(appContext)
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull()
        if (messaging != null && hasPerm) {
            updateTopicSubscription(messaging, TOPIC_ALL, true)
            updateTopicSubscription(messaging, TOPIC_NEWS, true)
        }
        persistTokenIfSignedIn(appContext, token, hasPerm) { saved ->
            if (saved) markSynced(appContext, true)
        }
    }

    fun removeCurrentTokenOnSignOut(context: Context) {
        val appContext = context.applicationContext
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
        val db = runCatching {
            FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        }.getOrNull() ?: return
        runCatching { FirebaseMessaging.getInstance() }.getOrNull()?.token
            ?.addOnSuccessListener { token ->
                if (token.isNullOrBlank()) return@addOnSuccessListener
                db.collection("users")
                    .document(uid)
                    .collection("fcmTokens")
                    .document(tokenDocId(token))
                    .delete()
                    .addOnFailureListener { Log.w(TAG, "Failed clearing FCM token on sign-out", it) }
            }
    }

    private fun persistTokenIfSignedIn(
        context: Context,
        token: String,
        enabled: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) {
            onDone(false)
            return
        }
        val db = runCatching {
            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        }.getOrNull()
        if (db == null) {
            onDone(false)
            return
        }
        val payload = hashMapOf<String, Any>(
            "token" to token,
            "platform" to "android",
            "enabled" to enabled,
            "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}".take(80),
            "sdkInt" to Build.VERSION.SDK_INT,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users")
            .document(uid)
            .collection("fcmTokens")
            .document(tokenDocId(token))
            .set(payload, SetOptions.merge())
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { err ->
                Log.w(TAG, "Failed persisting FCM token", err)
                onDone(false)
            }
    }

    private fun updateTopicSubscription(messaging: FirebaseMessaging, topic: String, subscribe: Boolean) {
        val task = if (subscribe) messaging.subscribeToTopic(topic) else messaging.unsubscribeFromTopic(topic)
        task.addOnFailureListener { err ->
            Log.w(TAG, "Topic update failed for $topic", err)
        }
    }
}
