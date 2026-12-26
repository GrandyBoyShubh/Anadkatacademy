package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ExamNotificationHelper {
    const val CHANNEL_EXAM_ID = "anadkat_exam_updates"
    const val CHANNEL_FEE_ID = "anadkat_fee_reminders"
    const val CHANNEL_ATTENDANCE_ID = "anadkat_attendance_alerts"
    const val CHANNEL_DOUBTS_ID = "anadkat_doubt_alerts"

    const val EXTRA_TARGET_TAB = "extra_target_tab"
    const val TAB_UPDATES = "updates"
    const val TAB_FEES = "fees"
    const val TAB_ATTENDANCE = "attendance"
    const val TAB_DOUBTS = "doubts"

    // Kept for backwards compatibility with existing callers
    const val CHANNEL_ID = CHANNEL_EXAM_ID

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_EXAM_ID,
                    "Exam & Homework Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Live alerts for exam schedules, results, and new homework at Anadkat Academy."
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_FEE_ID,
                    "Fee Reminders & Receipts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Tuition installment due reminders and payment confirmation receipts."
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_ATTENDANCE_ID,
                    "Attendance Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Instant alerts when a student is marked absent or late."
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_DOUBTS_ID,
                    "Doubt Questions & Solutions",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Real-time alerts when students post doubts or teachers send Solution PDFs."
                    enableVibration(true)
                }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    fun channelForAlertType(type: String): String = when (type.uppercase()) {
        "FEE_REMINDER", "FEE" -> CHANNEL_FEE_ID
        "ATTENDANCE_ALERT", "ATTENDANCE" -> CHANNEL_ATTENDANCE_ID
        "DOUBT_ALERT", "DOUBT", "DOUBTS" -> CHANNEL_DOUBTS_ID
        else -> CHANNEL_EXAM_ID
    }

    fun targetTabForAlertType(type: String): String = when (type.uppercase()) {
        "FEE_REMINDER", "FEE" -> TAB_FEES
        "ATTENDANCE_ALERT", "ATTENDANCE" -> TAB_ATTENDANCE
        "DOUBT_ALERT", "DOUBT", "DOUBTS" -> TAB_DOUBTS
        else -> TAB_UPDATES
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showExamUpdateNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        channelId: String = CHANNEL_EXAM_ID,
        targetTab: String = TAB_UPDATES
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_TAB, targetTab)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.academy_notification_accent))
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun sendTestNotification(context: Context, isTeacher: Boolean): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val channelId = if (isTeacher) CHANNEL_DOUBTS_ID else CHANNEL_EXAM_ID
        val targetTab = if (isTeacher) TAB_DOUBTS else TAB_UPDATES
        showExamUpdateNotification(
            context = context,
            notificationId = "academy_test_alert".hashCode(),
            title = "Anadkat Academy Alerts Ready",
            message = if (isTeacher) {
                "Notifications are active. You will be alerted for new student doubts and follow-ups."
            } else {
                "Notifications are active. You will be alerted for exam notices, attendance, fees, and doubt solutions."
            },
            channelId = channelId,
            targetTab = targetTab
        )
        return true
    }

    fun openSystemNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
