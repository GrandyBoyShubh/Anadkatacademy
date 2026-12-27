package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcademyTheme
import com.example.util.PaperPdfHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Thread-safe, lazy PDF page renderer backed by a bounded LRU bitmap cache.
 * - Guards all PdfRenderer calls with a Mutex so two pages are never opened simultaneously
 *   and close() never races with an active native render() call.
 * - Never calls Bitmap.recycle() manually so Compose/HWUI RenderThread cannot crash with
 *   "Canvas: trying to use a recycled bitmap".
 * - Caps cache size and render resolution so large multi-set papers never OOM.
 */
private class SafePdfController(
    private val file: File,
    private val maxRenderWidthPx: Int
) {
    private val mutex = Mutex()
    private var descriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    @Volatile
    private var closed = false

    private val cache = object : LruCache<Int, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }

    suspend fun openAndReadAspectRatios(): Result<List<Float>> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                check(!closed) { "Viewer closed." }
                require(file.exists() && file.canRead() && file.length() > 0L) {
                    "Generated PDF file is empty or unreadable."
                }
                closeInternal()
                val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = try {
                    PdfRenderer(fd)
                } catch (t: Throwable) {
                    runCatching { fd.close() }
                    throw t
                }
                descriptor = fd
                renderer = r
                val count = r.pageCount
                require(count > 0) { "This PDF has no pages." }
                val ratios = ArrayList<Float>(count)
                for (i in 0 until count) {
                    r.openPage(i).use { p ->
                        val ratio = if (p.height > 0) p.width.toFloat() / p.height.toFloat() else A4_RATIO
                        ratios.add(ratio.coerceIn(0.4f, 2.5f))
                    }
                }
                ratios
            }.onFailure {
                closeInternal()
            }
        }
    }

    suspend fun renderPage(index: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (closed) return@withContext null
        synchronized(cache) {
            cache.get(index)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        }
        mutex.withLock {
            if (closed) return@withContext null
            synchronized(cache) {
                cache.get(index)?.takeIf { !it.isRecycled }?.let { return@withContext it }
            }
            val r = renderer ?: return@withContext null
            if (index !in 0 until r.pageCount) return@withContext null
            try {
                r.openPage(index).use { page ->
                    val safeSrcW = page.width.coerceAtLeast(1)
                    val safeSrcH = page.height.coerceAtLeast(1)
                    val targetW = maxRenderWidthPx.coerceIn(480, 960)
                    val scale = targetW.toFloat() / safeSrcW.toFloat()
                    var outW = targetW
                    var outH = (safeSrcH * scale).roundToInt().coerceAtLeast(1)
                    // Keep individual bitmap under ~8 MB so Canvas/HWUI never fails or OOMs.
                    val estBytes = outW.toLong() * outH.toLong() * 4L
                    if (estBytes > MAX_SINGLE_BITMAP_BYTES) {
                        val shrink = kotlin.math.sqrt(MAX_SINGLE_BITMAP_BYTES.toDouble() / estBytes.toDouble())
                        outW = (outW * shrink).roundToInt().coerceAtLeast(360)
                        outH = (outH * shrink).roundToInt().coerceAtLeast(360)
                    }
                    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    synchronized(cache) {
                        cache.put(index, bmp)
                    }
                    bmp
                }
            } catch (_: OutOfMemoryError) {
                synchronized(cache) { cache.evictAll() }
                null
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun closeAsync() {
        closed = true
        cleanupScope.launch {
            mutex.withLock {
                closeInternal()
            }
        }
    }

    private fun closeInternal() {
        synchronized(cache) {
            cache.evictAll()
        }
        runCatching { renderer?.close() }
        renderer = null
        runCatching { descriptor?.close() }
        descriptor = null
    }

    companion object {
        private const val A4_RATIO = 0.707f
        private const val MAX_SINGLE_BITMAP_BYTES = 8L * 1024L * 1024L
        private const val MAX_CACHE_BYTES = 20 * 1024 * 1024 // ~4-5 A4 pages max in memory
        private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

@Composable
fun InAppPdfViewerScreen(
    pdfFile: File,
    title: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val maxRenderWidthPx = remember(context) {
        val w = context.resources.displayMetrics.widthPixels
        w.coerceIn(540, 960)
    }
    val controller = remember(pdfFile) { SafePdfController(pdfFile, maxRenderWidthPx) }

    var pageRatios by remember(pdfFile) { mutableStateOf<List<Float>>(emptyList()) }
    var loading by remember(pdfFile) { mutableStateOf(true) }
    var errorMsg by remember(pdfFile) { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()
    val hScrollState = rememberScrollState()

    val currentPageIndex by remember {
        derivedStateOf { (listState.firstVisibleItemIndex + 1).coerceAtLeast(1) }
    }

    LaunchedEffect(controller) {
        loading = true
        errorMsg = null
        controller.openAndReadAspectRatios()
            .onSuccess { ratios -> pageRatios = ratios }
            .onFailure { err -> errorMsg = err.message ?: "Unable to preview this PDF." }
        loading = false
    }

    DisposableEffect(controller) {
        onDispose {
            controller.closeAsync()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_viewer_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (pageRatios.isNotEmpty()) "Page $currentPageIndex of ${pageRatios.size}" else "PDF Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) },
                            enabled = zoomScale > 1f
                        ) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                        }
                        if (zoomScale > 1f) {
                            TextButton(
                                onClick = { zoomScale = 1f },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("${(zoomScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.25f) },
                            enabled = zoomScale < 2.25f
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { printPdfFile(context, pdfFile, title) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pdf_viewer_print")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print")
                    }
                    Button(
                        onClick = {
                            runCatching { PaperPdfHelper.shareExistingPdf(context, pdfFile, title) }
                                .onFailure { Toast.makeText(context, it.message ?: "Share failed", Toast.LENGTH_SHORT).show() }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pdf_viewer_share")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            val basePageWidth = (maxWidth - 28.dp).coerceAtLeast(120.dp)
            val displayPageWidth = basePageWidth * zoomScale

            when {
                loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = AcademyTheme.semantic.goldAccent)
                        Text("Preparing preview…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                errorMsg != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            errorMsg ?: "Preview unavailable",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "You can still Print or Share the generated PDF using the buttons below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    val scrollModifier = if (zoomScale > 1f) {
                        Modifier.fillMaxSize().horizontalScroll(hScrollState)
                    } else {
                        Modifier.fillMaxSize()
                    }
                    Box(modifier = scrollModifier) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .width(displayPageWidth + 28.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            itemsIndexed(
                                items = pageRatios,
                                key = { idx, _ -> "${pdfFile.name}_$idx" }
                            ) { idx, ratio ->
                                LazyPdfPageCard(
                                    controller = controller,
                                    pageIndex = idx,
                                    totalPages = pageRatios.size,
                                    aspectRatio = ratio,
                                    modifier = Modifier.width(displayPageWidth)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LazyPdfPageCard(
    controller: SafePdfController,
    pageIndex: Int,
    totalPages: Int,
    aspectRatio: Float,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(controller, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(controller, pageIndex) { mutableStateOf(false) }

    LaunchedEffect(controller, pageIndex) {
        failed = false
        val rendered = controller.renderPage(pageIndex)
        if (rendered != null && !rendered.isRecycled) {
            bitmap = rendered
        } else {
            failed = true
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            shadowElevation = 4.dp,
            color = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .border(1.dp, AcademyTheme.semantic.cardBorder, RoundedCornerShape(6.dp))
        ) {
            val bmp = bitmap
            when {
                bmp != null && !bmp.isRecycled -> {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Page ${pageIndex + 1}",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                failed -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Could not render page ${pageIndex + 1}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = AcademyTheme.semantic.goldAccent
                        )
                    }
                }
            }
        }
        Text(
            text = "Page ${pageIndex + 1} / $totalPages",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

private fun printPdfFile(context: Context, file: File, jobName: String) {
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: throw IllegalStateException("Printing is not available on this device.")
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    } catch (e: Exception) {
        Toast.makeText(context, e.message ?: "Could not open print dialog.", Toast.LENGTH_SHORT).show()
    }
}
