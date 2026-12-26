package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademyTheme
import com.example.util.RazorpayAdminConfig
import com.example.util.RazorpayFeeHelper
import kotlinx.coroutines.launch

@Composable
fun RazorpaySettingsDialog(
    initial: RazorpayAdminConfig,
    onDismiss: () -> Unit,
    onSave: (RazorpayAdminConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember(initial) { mutableStateOf(initial.webAppUrl) }
    var secret by remember(initial) {
        mutableStateOf(initial.adminSecret.ifBlank { RazorpayFeeHelper.generateStrongSecret() })
    }
    var detectedKeyId by remember(initial) { mutableStateOf(initial.keyId) }
    var detectedMode by remember(initial) { mutableStateOf(initial.mode.ifBlank { "test" }) }
    var testing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun copyText(label: String, value: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied!", Toast.LENGTH_SHORT).show()
    }

    val cleanConfig = RazorpayAdminConfig(
        webAppUrl = url.trim(),
        adminSecret = secret.trim(),
        keyId = detectedKeyId.trim(),
        mode = detectedMode
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Razorpay Online Tuition Fees", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AcademyTheme.semantic.infoContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "One-Time Setup (Keeps Key Secret Off APK)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.semantic.info
                        )
                        Text(
                            "1. Open script.google.com -> New project -> paste the copied script into Code.gs.\n" +
                                "2. Gear icon -> Script Properties -> add:\n" +
                                "   • RAZORPAY_KEY_ID (from Razorpay Dashboard)\n" +
                                "   • RAZORPAY_KEY_SECRET (stays safely on server)\n" +
                                "   • ADMIN_BRIDGE_SECRET (copy the secret below)\n" +
                                "3. Deploy -> Web app (Execute as: Me, Access: Anyone).\n" +
                                "4. Paste the /exec URL below -> Test Connection -> Save.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedButton(
                    onClick = { copyText("Razorpay Apps Script code", RazorpayFeeHelper.APPS_SCRIPT_SETUP_CODE) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Razorpay Apps Script Code")
                }

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; statusText = null },
                    label = { Text("Apps Script Web App URL (/exec)") },
                    placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it; statusText = null },
                    label = { Text("ADMIN_BRIDGE_SECRET (min 12 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { copyText("ADMIN_BRIDGE_SECRET", secret.trim()) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { secret = RazorpayFeeHelper.generateStrongSecret(); statusText = null },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }

                if (detectedKeyId.isNotBlank()) {
                    Text(
                        text = "Detected: $detectedKeyId (${detectedMode.uppercase()} mode)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcademyTheme.semantic.success
                    )
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            testing = true
                            statusText = null
                            RazorpayFeeHelper.testConnection(cleanConfig.webAppUrl)
                                .onSuccess { (msg, meta) ->
                                    val parts = meta.split("|")
                                    detectedKeyId = parts.getOrNull(0).orEmpty()
                                    detectedMode = parts.getOrNull(1).orEmpty().ifBlank { "test" }
                                    statusText = true to msg
                                }
                                .onFailure { err ->
                                    statusText = false to (err.message ?: "Connection failed.")
                                }
                            testing = false
                        }
                    },
                    enabled = !testing && cleanConfig.webAppUrl.startsWith("https://script.google.com/macros/s/"),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Testing…")
                    } else {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Connection")
                    }
                }

                statusText?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) AcademyTheme.semantic.success else MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    "Your RAZORPAY_KEY_SECRET stays strictly inside Google Apps Script. Every student payment is verified server-side via HMAC-SHA256.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cleanConfig) },
                enabled = cleanConfig.isConfigured,
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_razorpay_config_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
