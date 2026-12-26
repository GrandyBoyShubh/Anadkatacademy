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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademyTheme
import com.example.util.DriveBridgeConfig
import com.example.util.GoogleDriveVideoHelper
import kotlinx.coroutines.launch

@Composable
fun DriveBridgeSettingsDialog(
    initial: DriveBridgeConfig,
    onDismiss: () -> Unit,
    onSave: (DriveBridgeConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember(initial) { mutableStateOf(initial.webAppUrl) }
    var secret by remember(initial) { mutableStateOf(initial.bridgeSecret.ifBlank { GoogleDriveVideoHelper.generateStrongSecret() }) }
    var ownerEmail by remember(initial) { mutableStateOf(initial.ownerEmail) }
    var testing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun copyText(label: String, value: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied!", Toast.LENGTH_SHORT).show()
    }

    val cleanConfig = DriveBridgeConfig(url.trim(), secret.trim(), ownerEmail.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Shared 5 TB Google Drive", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        Text("One-Time Admin Setup", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = AcademyTheme.semantic.info)
                        Text(
                            "1. Open script.google.com on your 5 TB Google account -> New project.\n" +
                                "2. Paste the copied script into Code.gs (includes Drive scope trigger).\n" +
                                "3. Gear icon -> Script Properties -> add BRIDGE_SECRET with the secret below.\n" +
                                "4. Select authorizeDriveOnce -> Run -> Review permissions -> Allow Drive access.\n" +
                                "5. Deploy -> Web app (Execute as: Me, Access: Anyone). If updating, pick Manage deployments -> Edit -> New version -> Deploy.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedButton(
                    onClick = { copyText("Apps Script code", GoogleDriveVideoHelper.APPS_SCRIPT_SETUP_CODE) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Apps Script Code")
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
                    label = { Text("BRIDGE_SECRET (min 12 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { copyText("BRIDGE_SECRET", secret.trim()) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { secret = GoogleDriveVideoHelper.generateStrongSecret(); statusText = null },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }

                OutlinedTextField(
                    value = ownerEmail,
                    onValueChange = { ownerEmail = it },
                    label = { Text("Drive Account Email (optional label)") },
                    placeholder = { Text("academy.drive@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            testing = true
                            statusText = null
                            GoogleDriveVideoHelper.testBridgeConnection(cleanConfig)
                                .onSuccess { msg -> statusText = true to msg }
                                .onFailure { err -> statusText = false to (err.message ?: "Connection failed.") }
                            testing = false
                        }
                    },
                    enabled = !testing && cleanConfig.isConfigured,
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
                    "Once saved, ALL teachers upload straight to this single 5 TB Drive with zero sign-in popups.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cleanConfig) },
                enabled = cleanConfig.isConfigured,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
