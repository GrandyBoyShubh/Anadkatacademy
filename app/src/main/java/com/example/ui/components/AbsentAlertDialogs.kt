package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademyFormat
import com.example.data.AttendanceStatus
import com.example.ui.theme.AcademicAmberBright
import com.example.ui.theme.AcademyNavyDeep
import com.example.ui.theme.AcademyTheme
import com.example.viewmodel.AbsentAlertSummaryItem

/**
 * Normalizes an Indian mobile number for wa.me links.
 */
private fun normalizeWhatsAppDigits(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return when {
        digits.length == 10 -> "91$digits"
        digits.length > 10 && digits.startsWith("0") -> "91${digits.drop(1)}"
        else -> digits
    }
}

/**
 * Post-save summary shown whenever attendance save produces Absent / Late alerts.
 * Honestly reports in-app alert queue status vs. unconfigured WhatsApp/SMS gateway,
 * and gives staff a one-tap wa.me fallback per student for immediate outreach.
 */
@Composable
fun AbsentAlertsSummaryDialog(
    alerts: List<AbsentAlertSummaryItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val absentCount = alerts.count { it.status == AttendanceStatus.ABSENT }
    val lateCount = alerts.count { it.status == AttendanceStatus.LATE }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = academyGlassDialogContainerColor(),
        icon = {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = AcademyTheme.semantic.warning
            )
        },
        title = {
            Text(
                text = "Absent Alerts Summary",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = buildString {
                        append("Attendance saved. ")
                        if (absentCount > 0) append("$absentCount Absent")
                        if (absentCount > 0 && lateCount > 0) append(", ")
                        if (lateCount > 0) append("$lateCount Late")
                        append(" student${if (alerts.size == 1) "" else "s"} flagged.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AcademyTheme.semantic.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AcademyTheme.semantic.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Automated WhatsApp/SMS: Not configured yet",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "In-app alerts are queued for linked student & parent accounts. Use the WhatsApp buttons below to message parents immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                alerts.forEach { item ->
                    val student = item.student
                    val statusWord = if (item.status == AttendanceStatus.ABSENT) "Absent" else "Late"
                    val waDigits = normalizeWhatsAppDigits(student.parentPhone)
                    val displayDate = AcademyFormat.formatDisplayDate(item.date)
                    val messageText = "Namaste ${student.parentName.ifBlank { "Parent" }}, ${student.fullName} was marked $statusWord for ${item.subject.ifBlank { "class" }} on $displayDate at MIT Sir's Anadkat Academy (${student.branchEnum.shortLabel})."

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.fullName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = buildString {
                                            append("Parent: ")
                                            append(student.parentPhone.ifBlank { "No phone saved" })
                                            if (student.parentOwnerUid.isNotBlank()) append(" • Linked")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = statusWord,
                                    color = if (item.status == AttendanceStatus.ABSENT) AcademyTheme.semantic.danger else AcademyTheme.semantic.warning,
                                    containerColor = if (item.status == AttendanceStatus.ABSENT) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.warningContainer
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = AcademyTheme.semantic.success,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "In-app alert queued",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (waDigits.length >= 10) {
                                    OutlinedButton(
                                        onClick = {
                                            val uri = Uri.parse("https://wa.me/$waDigits?text=${Uri.encode(messageText)}")
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("absent_wa_btn_${student.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Message,
                                            contentDescription = "Send WhatsApp alert to parent of ${student.fullName}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcademicAmberBright,
                    contentColor = AcademyNavyDeep
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dismiss_absent_alerts_summary")
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Admin Messaging Gateway configuration guide dialog under More -> Integrations & System.
 * Honest documentation — zero hardcoded keys and zero simulated "connected" toggles.
 */
@Composable
fun MessagingGatewaySettingsDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = academyGlassDialogContainerColor(),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Messaging Gateway Settings") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AcademyTheme.semantic.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = AcademyTheme.semantic.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Status: Not configured yet",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "Every Absent or Late attendance mark already queues an in-app alert for both the student and their linked Parent Portal account, with gateway-ready phone and channel metadata. Staff can also tap WhatsApp (wa.me) immediately after saving attendance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                Text(
                    text = "To enable automated WhatsApp Business / SMS dispatch later:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "1. Add provider secrets securely in the AI Studio Secrets panel or Firebase Functions Secret Manager:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "WHATSAPP_TOKEN\nWHATSAPP_PHONE_NUMBER_ID\nTWILIO_ACCOUNT_SID\nTWILIO_AUTH_TOKEN",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = "2. Deploy a Cloud Function trigger on pushNotifications where type == \"ATTENDANCE_ALERT\" and gatewayStatus == \"GATEWAY_NOT_CONFIGURED\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "3. Never store API tokens directly inside Android source files or Firestore documents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close")
            }
        }
    )
}
