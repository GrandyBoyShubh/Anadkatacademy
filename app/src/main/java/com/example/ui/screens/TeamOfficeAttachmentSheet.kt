package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AcademyFormat
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.academyGlassTopAppBarColors
import com.example.ui.theme.AcademyTheme
import com.example.util.TeamOfficeApiService
import com.example.util.TeamOfficeAttachment
import com.example.util.TeamOfficeConfig
import kotlinx.coroutines.launch

/**
 * Modular Team Office Attachment API Interface (Scaffold).
 * Ready to connect by supplying your HTTPS Base URL and Auth Token — no credentials hardcoded.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamOfficeAttachmentsScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var baseUrl by remember { mutableStateOf("") }
    var authToken by remember { mutableStateOf("") }
    var workspaceId by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Scaffold mode — enter your Team Office HTTPS endpoint & token to connect.") }
    var attachments by remember { mutableStateOf<List<TeamOfficeAttachment>>(emptyList()) }
    var connected by remember { mutableStateOf(false) }

    val service = remember {
        TeamOfficeApiService {
            TeamOfficeConfig(
                baseUrl = baseUrl,
                authToken = authToken,
                workspaceId = workspaceId
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = academyGlassTopAppBarColors(),
                title = { Text("Team Office Attachments") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AcademyCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("API Connection Scaffold", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(
                            text = if (connected) "Connected" else "Ready to Connect",
                            color = if (connected) AcademyTheme.semantic.success else AcademyTheme.semantic.warning,
                            containerColor = if (connected) AcademyTheme.semantic.successContainer else AcademyTheme.semantic.warningContainer
                        )
                    }
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL (https://api.teamoffice.example)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("team_office_base_url")
                    )
                    OutlinedTextField(
                        value = authToken,
                        onValueChange = { authToken = it },
                        label = { Text("Auth Bearer Token (session only)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("team_office_auth_token")
                    )
                    OutlinedTextField(
                        value = workspaceId,
                        onValueChange = { workspaceId = it },
                        label = { Text("Workspace ID (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    service.checkHealth()
                                        .onSuccess { msg ->
                                            connected = true
                                            statusMessage = msg
                                        }
                                        .onFailure { err ->
                                            connected = false
                                            statusMessage = err.localizedMessage ?: "Connection failed."
                                        }
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("team_office_test_btn")
                        ) {
                            Icon(if (connected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Test Connection")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    service.listAttachments()
                                        .onSuccess { list ->
                                            attachments = list
                                            statusMessage = if (list.isEmpty()) "No attachments returned yet." else "Loaded ${list.size} attachment(s)."
                                        }
                                        .onFailure { err ->
                                            statusMessage = err.localizedMessage ?: "Could not list files."
                                        }
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("List Files") }
                    }
                }
            }

            if (attachments.isEmpty()) {
                EmptyStateView(
                    title = "No synced Team Office files",
                    subtitle = "Endpoints wired: GET /v1/health, GET /v1/attachments, POST /v1/attachments. Add your credentials above to go live.",
                    icon = Icons.Rounded.AttachFile
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(attachments, key = { it.id }) { att ->
                        AcademyCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(att.fileName, fontWeight = FontWeight.Bold)
                                Text(
                                    "${att.mimeType} • ${AcademyFormat.formatFileSize(att.sizeBytes)} • ${att.folder}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
