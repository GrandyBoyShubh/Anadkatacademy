package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.notifications.FcmTokenManager
import com.example.ui.theme.AcademyTheme
import com.example.util.ExamNotificationHelper
import kotlinx.coroutines.launch

@Composable
fun NotificationPermissionBanner(
    title: String,
    subtitle: String,
    onEnableClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AcademyCard(modifier = modifier.fillMaxWidth().testTag("notification_permission_banner")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AcademyTheme.semantic.warningContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = "Notifications disabled",
                        tint = AcademyTheme.semantic.warning
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEnableClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("enable_notifications_banner_btn")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enable Alerts")
                }
                OutlinedButton(
                    onClick = onOpenSettingsClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("notification_settings_banner_btn")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Open notification settings", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsDialog(
    profile: UserProfile,
    isTeacher: Boolean,
    hasPermission: Boolean,
    onDismiss: () -> Unit,
    onRequestPermission: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val active = profile.alertsEnabled && hasPermission
    val topics = remember(profile.role, profile.branch, profile.board, profile.grade, profile.alertsEnabled) {
        if (!profile.alertsEnabled) emptyList() else FcmTokenManager.desiredTopicsFor(profile).sorted()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Push Notifications", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alert Status", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isTeacher) {
                                "New doubts, follow-ups, and branch notices"
                            } else {
                                "Exam alerts, attendance, fees & doubt replies"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (active) "Active" else if (!profile.alertsEnabled) "Paused" else "Permission Off",
                        color = if (active) AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                        containerColor = if (active) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                    )
                }

                if (!hasPermission) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dialog_enable_notifications_btn")
                        ) {
                            Text("Allow Permission")
                        }
                        OutlinedButton(
                            onClick = { ExamNotificationHelper.openSystemNotificationSettings(context) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Settings")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Receive Live Alerts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (topics.isEmpty()) "No active topics" else topics.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.alertsEnabled,
                        onCheckedChange = onToggleAlerts,
                        modifier = Modifier.testTag("dialog_alerts_switch")
                    )
                }

                Button(
                    onClick = {
                        val sent = ExamNotificationHelper.sendTestNotification(context, isTeacher)
                        if (sent) {
                            Toast.makeText(context, "Test alert sent to your status bar!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Allow notification permission first.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("send_test_notification_btn")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Test Notification")
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            FcmTokenManager.fetchToken()
                                .onSuccess { token ->
                                    clipboardManager.setText(AnnotatedString(token))
                                    Toast.makeText(context, "FCM token copied!", Toast.LENGTH_SHORT).show()
                                }
                                .onFailure {
                                    Toast.makeText(context, "Could not fetch FCM token on this device", Toast.LENGTH_SHORT).show()
                                }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dialog_copy_fcm_token_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy Device FCM Token")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
