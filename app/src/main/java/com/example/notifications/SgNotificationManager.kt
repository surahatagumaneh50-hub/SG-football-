package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.LocalAppPreferences
import com.example.data.model.BroadcastNotificationDoc

/**
 * Manages SG Football Android notification channels, API 33+ POST_NOTIFICATIONS permission checks,
 * real-time system push notification dispatch, and user preference/favorite filtering.
 */
object SgNotificationManager {
    const val CHANNEL_GOALS_CARDS = "sg_goals_cards"
    const val CHANNEL_MATCH_EVENTS = "sg_match_events"
    const val CHANNEL_TOURNAMENTS_NEWS = "sg_tournaments_news"
    const val CHANNEL_GENERAL = "sg_general"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_GOALS_CARDS,
                "Goals & Red Cards",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alerts for goals, penalties, red cards, and major match moments."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_MATCH_EVENTS,
                "Substitutions & Match Status",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts for kickoff, half-time, full-time, and live substitutions."
            },
            NotificationChannel(
                CHANNEL_TOURNAMENTS_NEWS,
                "Tournaments & News",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Updates from your followed clubs, tournaments, and breaking football news."
            },
            NotificationChannel(
                CHANNEL_GENERAL,
                "General Alerts",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Account and general platform notices."
            }
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!systemEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun channelForCategory(rawCategory: String): String {
        return when (rawCategory.uppercase()) {
            "GOAL", "PENALTY", "OWN_GOAL", "FREE_KICK_GOAL", "HEADER_GOAL",
            "RED_CARD", "SECOND_YELLOW" -> CHANNEL_GOALS_CARDS

            "SUBSTITUTION", "MATCH_START", "HALF_TIME", "FULL_TIME",
            "KICKOFF", "YELLOW_CARD", "CARD", "LINEUP" -> CHANNEL_MATCH_EVENTS

            "TOURNAMENT", "TOURNAMENT_INFO", "NEWS", "MEDIA" -> CHANNEL_TOURNAMENTS_NEWS
            else -> CHANNEL_GENERAL
        }
    }

    /** Maps broadcast categories onto the values allowed by Firestore users/{uid}/notifications rules. */
    fun toInboxCategory(rawCategory: String): String {
        return when (rawCategory.uppercase()) {
            "GOAL", "PENALTY", "OWN_GOAL", "FREE_KICK_GOAL", "HEADER_GOAL" -> "GOAL"
            "RED_CARD", "YELLOW_CARD", "SECOND_YELLOW", "CARD" -> "CARD"
            "MATCH_START", "HALF_TIME", "FULL_TIME", "KICKOFF", "SUBSTITUTION", "LINEUP" -> "KICKOFF"
            "TOURNAMENT", "TOURNAMENT_INFO" -> "TOURNAMENT"
            "MEDIA" -> "MEDIA"
            else -> "NEWS"
        }
    }

    fun shouldDeliverBroadcast(
        doc: BroadcastNotificationDoc,
        prefs: LocalAppPreferences,
        followedTournamentIds: Set<String>,
        followedTeamIds: Set<String>,
        currentUserId: String?
    ): Boolean {
        if (!prefs.notificationsEnabled) return false

        val cat = doc.category.uppercase()
        val categoryAllowed = when (cat) {
            "GOAL", "PENALTY", "OWN_GOAL", "FREE_KICK_GOAL", "HEADER_GOAL" -> prefs.notifyGoals
            "RED_CARD", "YELLOW_CARD", "SECOND_YELLOW", "CARD" -> prefs.notifyCards
            "SUBSTITUTION", "LINEUP" -> prefs.notifySubstitutions
            "MATCH_START", "HALF_TIME", "FULL_TIME", "KICKOFF" -> prefs.notifyKickoff
            "TOURNAMENT", "TOURNAMENT_INFO" -> prefs.notifyTournaments
            "NEWS", "MEDIA", "SYSTEM" -> prefs.notifyNews
            else -> prefs.notifyNews
        }
        if (!categoryAllowed) return false

        return when (doc.audience.uppercase()) {
            "SINGLE_USER" -> currentUserId != null && doc.targetId == currentUserId
            "TOURNAMENT_FOLLOWERS" -> doc.targetId.isBlank() ||
                followedTournamentIds.isEmpty() ||
                doc.targetId in followedTournamentIds
            "TEAM_FOLLOWERS" -> doc.targetId.isBlank() ||
                followedTeamIds.isEmpty() ||
                doc.targetId in followedTeamIds
            else -> true
        }
    }

    fun showPushNotification(
        context: Context,
        title: String,
        body: String,
        category: String,
        notificationKey: String = System.currentTimeMillis().toString()
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val channelId = channelForCategory(category)
        val priority = if (channelId == CHANNEL_GOALS_CARDS) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notification_category", category)
        }
        val requestCode = notificationKey.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "SG Football" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
