package com.example.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives real Firebase Cloud Messaging (FCM) pushes when the app is foregrounded,
 * backgrounded, or woken from a killed state, and dispatches them through SG Football channels.
 */
class SgFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FcmRegistrationHelper.syncNewTokenIfSignedIn(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title
            ?: data["title"]
            ?: "SG Football"
        val body = message.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: return
        val category = data["category"] ?: "NEWS"
        val key = message.messageId ?: data["id"] ?: System.currentTimeMillis().toString()

        SgNotificationManager.showPushNotification(
            context = applicationContext,
            title = title,
            body = body,
            category = category,
            notificationKey = key
        )
    }
}
