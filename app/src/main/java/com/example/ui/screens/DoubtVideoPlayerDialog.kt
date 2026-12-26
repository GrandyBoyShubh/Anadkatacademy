package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TeacherDoubt
import com.example.ui.theme.AcademyTheme
import com.example.util.GoogleDriveVideoHelper

private enum class DoubtPlayerMode { RESOLVING, DIRECT_NATIVE, DRIVE_WEBVIEW, RENDERER_CRASHED }

private fun safeReleaseVideoView(view: VideoView, isPrepared: Boolean) {
    runCatching { view.setOnPreparedListener(null) }
    runCatching { view.setOnErrorListener(null) }
    runCatching { view.setOnCompletionListener(null) }
    runCatching { view.setMediaController(null) }
    if (isPrepared) {
        runCatching { if (view.isPlaying) view.pause() }
    }
    // Avoid calling stopPlayback() unconditionally while MediaPlayer is still preparing (prevents state 4 error -38).
    runCatching { view.suspend() }
}

private fun safeDestroyWebView(view: WebView) {
    if (view.tag == "destroyed") return
    view.tag = "destroyed"
    runCatching { view.stopLoading() }
    runCatching { view.onPause() }
    runCatching { (view.parent as? ViewGroup)?.removeView(view) }
    runCatching { view.webChromeClient = null }
    runCatching { view.webViewClient = WebViewClient() }
    runCatching { view.removeAllViews() }
    runCatching { view.destroy() }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DoubtVideoPlayerDialog(
    doubt: TeacherDoubt,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var mode by remember(doubt.solutionVideoDriveFileId) { mutableStateOf(DoubtPlayerMode.RESOLVING) }
    var directUrl by remember(doubt.solutionVideoDriveFileId) { mutableStateOf<String?>(null) }
    var loading by remember(doubt.solutionVideoDriveFileId) { mutableStateOf(true) }
    var statusLabel by remember(doubt.solutionVideoDriveFileId) { mutableStateOf("Starting instant playback…") }
    var webRetryKey by remember { mutableIntStateOf(0) }
    var isVideoPrepared by remember(doubt.solutionVideoDriveFileId, mode) { mutableStateOf(false) }

    val embedUrl = remember(doubt.solutionVideoDriveFileId) {
        GoogleDriveVideoHelper.previewEmbedUrl(doubt.solutionVideoDriveFileId)
    }
    val openUrl = remember(doubt.solutionVideoDriveFileId, doubt.solutionVideoUrl) {
        doubt.solutionVideoUrl.ifBlank { GoogleDriveVideoHelper.viewLinkUrl(doubt.solutionVideoDriveFileId) }
    }
    val expiryLabel = remember(doubt.videoDeleteAfter) {
        GoogleDriveVideoHelper.formatRemainingTime(doubt.videoDeleteAfter)
    }

    LaunchedEffect(doubt.solutionVideoDriveFileId) {
        loading = true
        statusLabel = "Starting instant playback…"
        val resolved = GoogleDriveVideoHelper.resolvePlayableDirectUrl(doubt.solutionVideoDriveFileId)
        if (!resolved.isNullOrBlank()) {
            directUrl = resolved
            mode = DoubtPlayerMode.DIRECT_NATIVE
        } else {
            statusLabel = "Loading Google Drive player…"
            mode = DoubtPlayerMode.DRIVE_WEBVIEW
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                            Text(
                                text = "Video Explanation • ${doubt.subject}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = AcademyTheme.semantic.warning,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = expiryLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcademyTheme.semantic.warning
                                )
                            }
                        }
                        if (mode != DoubtPlayerMode.RESOLVING && !directUrl.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    loading = true
                                    if (mode == DoubtPlayerMode.DIRECT_NATIVE) {
                                        statusLabel = "Loading Google Drive player…"
                                        mode = DoubtPlayerMode.DRIVE_WEBVIEW
                                    } else {
                                        statusLabel = "Starting instant playback…"
                                        mode = DoubtPlayerMode.DIRECT_NATIVE
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_video_player_mode_btn")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (mode == DoubtPlayerMode.DIRECT_NATIVE) "Drive" else "Instant")
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_doubt_video_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close video")
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    when (mode) {
                        DoubtPlayerMode.DIRECT_NATIVE -> {
                            val streamUri = directUrl.orEmpty()
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        val controller = MediaController(ctx).apply {
                                            setAnchorView(this@apply)
                                        }
                                        setMediaController(controller)
                                        setOnPreparedListener { mp ->
                                            isVideoPrepared = true
                                            loading = false
                                            mp.setOnInfoListener { _, what, _ ->
                                                when (what) {
                                                    MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                                                        statusLabel = "Buffering…"
                                                        loading = true
                                                    }
                                                    MediaPlayer.MEDIA_INFO_BUFFERING_END,
                                                    MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> {
                                                        loading = false
                                                    }
                                                }
                                                false
                                            }
                                            start()
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            isVideoPrepared = false
                                            // Unsupported codec or stream error: fall back smoothly to Drive player
                                            post {
                                                statusLabel = "Switching to Google Drive player…"
                                                loading = true
                                                mode = DoubtPlayerMode.DRIVE_WEBVIEW
                                            }
                                            true
                                        }
                                        setVideoURI(Uri.parse(streamUri))
                                        requestFocus()
                                    }
                                },
                                onRelease = { view ->
                                    safeReleaseVideoView(view, isVideoPrepared)
                                    isVideoPrepared = false
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        DoubtPlayerMode.DRIVE_WEBVIEW -> {
                            androidx.compose.runtime.key(webRetryKey) {
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            settings.mediaPlaybackRequiresUserGesture = false
                                            settings.loadWithOverviewMode = true
                                            settings.useWideViewPort = true
                                            setBackgroundColor(android.graphics.Color.BLACK)
                                            webChromeClient = WebChromeClient()
                                            webViewClient = object : WebViewClient() {
                                                override fun onPageFinished(view: WebView?, url: String?) {
                                                    loading = false
                                                }

                                                override fun shouldOverrideUrlLoading(
                                                    view: WebView?,
                                                    request: WebResourceRequest?
                                                ): Boolean {
                                                    val target = request?.url ?: return false
                                                    val host = target.host.orEmpty().lowercase()
                                                    return !(host.endsWith("google.com") || host.endsWith("googleusercontent.com"))
                                                }

                                                override fun onRenderProcessGone(
                                                    view: WebView?,
                                                    detail: RenderProcessGoneDetail?
                                                ): Boolean {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && view != null) {
                                                        safeDestroyWebView(view)
                                                    }
                                                    loading = false
                                                    mode = DoubtPlayerMode.RENDERER_CRASHED
                                                    return true
                                                }
                                            }
                                            loadUrl(embedUrl)
                                        }
                                    },
                                    onRelease = { view ->
                                        safeDestroyWebView(view)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        DoubtPlayerMode.RENDERER_CRASHED -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = "The embedded player stopped unexpectedly.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Retry loading here or open the video directly in Google Drive.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            loading = true
                                            statusLabel = "Reloading Google Drive player…"
                                            webRetryKey++
                                            mode = DoubtPlayerMode.DRIVE_WEBVIEW
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Retry", color = Color.White)
                                    }
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(openUrl)).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }.onFailure {
                                                Toast.makeText(context, "No app available to open video link.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open in Drive")
                                    }
                                }
                            }
                        }

                        DoubtPlayerMode.RESOLVING -> Unit
                    }

                    if (loading && mode != DoubtPlayerMode.RENDERER_CRASHED) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = AcademyTheme.semantic.goldAccent)
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (mode == DoubtPlayerMode.DIRECT_NATIVE) {
                                "Instant stream • Expires 24 hrs after first view"
                            } else {
                                "This video expires 24 hrs after first view."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(openUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "No app available to open video link.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open in Drive")
                        }
                    }
                }
            }
        }
    }
}
