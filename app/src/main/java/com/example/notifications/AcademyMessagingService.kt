package com.example.notifications

import android.util.Log
import com.example.util.ExamNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AcademyMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token refreshed")
        val uid = Firebase.auth.currentUser?.uid ?: return
        serviceScope.launch {
            FcmTokenManager.syncTokenOnly(applicationContext, uid, token)
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        val alertType = data["type"].orEmpty().ifBlank { "EXAM_ALERT" }
        val title = remoteMessage.notification?.title
            ?: data["title"]
            ?: "Anadkat Academy"
        val body = remoteMessage.notification?.body
            ?: data["message"]
            ?: data["body"]
            ?: "You have a new update from MIT Sir's Anadkat Academy."

        val channelId = data["channelId"].orEmpty().ifBlank {
            ExamNotificationHelper.channelForAlertType(alertType)
        }
        val targetTab = data["targetTab"].orEmpty().ifBlank {
            ExamNotificationHelper.targetTabForAlertType(alertType)
        }
        val notifId = (data["notificationId"] ?: remoteMessage.messageId ?: title).hashCode()

        ExamNotificationHelper.showExamUpdateNotification(
            context = applicationContext,
            notificationId = notifId,
            title = title,
            message = body,
            channelId = channelId,
            targetTab = targetTab
        )
    }

    companion object {
        private const val TAG = "AcademyFCM"
    }
}
