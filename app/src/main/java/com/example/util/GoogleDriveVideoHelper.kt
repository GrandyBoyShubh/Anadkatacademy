package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import kotlin.math.max

data class DriveBridgeConfig(
    val webAppUrl: String = "",
    val bridgeSecret: String = "",
    val ownerEmail: String = ""
) {
    val isConfigured: Boolean
        get() = webAppUrl.startsWith("https://script.google.com/macros/s/") && bridgeSecret.length >= 12
}

data class UploadedDriveVideo(
    val fileId: String,
    val viewUrl: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
)

data class PickedVideoInfo(
    val uri: Uri,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
)

/**
 * Shared single-account Google Drive helper using an owner-deployed Google Apps Script bridge.
 * - ONE single 5 TB academy Google Drive account stores all teacher explanation videos.
 * - Teachers NEVER sign in or connect their own Google Drive.
 * - NO Drive password or OAuth refresh token ever leaves Google's servers or ships inside the APK.
 * - Videos stream directly to Google Drive via one-time resumable upload URLs (supports up to 500 MB).
 */
object GoogleDriveVideoHelper {

    const val MAX_VIDEO_BYTES = 500L * 1024L * 1024L // 500 MB per explanation video
    private const val CHUNK_BYTES = 256 * 1024 // 256 KB Drive resumable alignment

    private val ALLOWED_VIDEO_MIMES = setOf(
        "video/mp4",
        "video/webm",
        "video/quicktime",
        "video/3gpp",
        "video/x-matroska"
    )

    fun generateStrongSecret(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        val rng = SecureRandom()
        return buildString(28) {
            repeat(28) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
    }

    suspend fun inspectPickedVideo(context: Context, uri: Uri): Result<PickedVideoInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var name = "doubt_solution_${System.currentTimeMillis()}.mp4"
            var size = -1L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx)
                }
            }
            if (size <= 0L) {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) size = afd.length
                }
            }
            val rawMime = resolver.getType(uri)?.lowercase()?.trim().orEmpty()
            val safeMime = when {
                rawMime in ALLOWED_VIDEO_MIMES -> rawMime
                name.endsWith(".mov", true) -> "video/quicktime"
                name.endsWith(".webm", true) -> "video/webm"
                name.endsWith(".3gp", true) -> "video/3gpp"
                name.endsWith(".mkv", true) -> "video/x-matroska"
                else -> "video/mp4"
            }
            require(size <= 0L || size <= MAX_VIDEO_BYTES) {
                "Video exceeds the 500 MB limit. Please pick or trim a shorter clip."
            }
            PickedVideoInfo(
                uri = uri,
                fileName = name.take(150),
                mimeType = safeMime,
                sizeBytes = size.coerceAtLeast(0L)
            )
        }
    }

    fun previewEmbedUrl(driveFileId: String): String =
        "https://drive.google.com/file/d/${driveFileId.trim()}/preview"

    fun viewLinkUrl(driveFileId: String): String =
        "https://drive.google.com/file/d/${driveFileId.trim()}/view"

    /**
     * Direct raw-file stream URL that bypasses Google Drive's slow video processing/transcoding step.
     * Passing confirm=t bypasses the large-file virus-scan HTML interstitial on public-by-link files.
     */
    fun directStreamUrl(driveFileId: String): String =
        "https://drive.usercontent.google.com/download?id=${driveFileId.trim()}&export=download&confirm=t"

    /**
     * Probes the direct stream endpoint with a 1-byte range request so we only hand a real video
     * URL to Android's native VideoView and fall back cleanly to Drive's /preview player if HTML is returned.
     */
    suspend fun resolvePlayableDirectUrl(driveFileId: String): String? = withContext(Dispatchers.IO) {
        val id = driveFileId.trim()
        if (id.isBlank()) return@withContext null
        val candidates = listOf(
            directStreamUrl(id),
            "https://drive.google.com/uc?export=download&confirm=t&id=$id"
        )
        for (candidate in candidates) {
            val result = runCatching {
                var currentUrl = candidate
                var hops = 0
                while (hops < 5) {
                    val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        instanceFollowRedirects = false
                        setRequestProperty("Range", "bytes=0-0")
                        connectTimeout = 10_000
                        readTimeout = 10_000
                    }
                    try {
                        val code = conn.responseCode
                        if (code in listOf(301, 302, 303, 307, 308)) {
                            val loc = conn.getHeaderField("Location") ?: return@runCatching null
                            currentUrl = loc
                            hops++
                            continue
                        }
                        if (code == 200 || code == 206) {
                            val ct = conn.contentType?.lowercase().orEmpty()
                            return@runCatching if (ct.startsWith("video/") || ct.contains("octet-stream")) {
                                currentUrl
                            } else {
                                null
                            }
                        }
                        return@runCatching null
                    } finally {
                        conn.disconnect()
                    }
                }
                null
            }.getOrNull()
            if (!result.isNullOrBlank()) return@withContext result
        }
        null
    }

    fun formatRemainingTime(deleteAfter: Timestamp?): String {
        if (deleteAfter == null) return "Auto-deletes 24h after viewing"
        val remMs = deleteAfter.toDate().time - System.currentTimeMillis()
        if (remMs <= 0L) return "Expired"
        val totalMin = remMs / 60_000L
        val hours = totalMin / 60L
        val mins = totalMin % 60L
        return if (hours > 0L) "${hours}h ${mins}m left" else "${max(1L, mins)}m left"
    }

    private fun readErrorBody(conn: HttpURLConnection): String = runCatching {
        conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(300)
    }.getOrDefault("")

    /**
     * Posts JSON to Google Apps Script Web App and properly follows the HTTP 302 -> GET redirect
     * used by script.googleusercontent.com responses.
     */
    private fun postToBridge(config: DriveBridgeConfig, payload: JSONObject): JSONObject {
        require(config.isConfigured) {
            "Academy Google Drive is not set up yet. Ask the Main Admin to connect it once in Doubts Inbox → Drive Setup."
        }
        payload.put("secret", config.bridgeSecret)

        val conn = (URL(config.webAppUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 25_000
            readTimeout = 30_000
        }
        val responseBody: String
        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            responseBody = if (code in listOf(301, 302, 303, 307, 308)) {
                val redirectUrl = conn.getHeaderField("Location")
                    ?: throw IllegalStateException("Apps Script redirect missing Location header.")
                conn.disconnect()
                val getConn = (URL(redirectUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 25_000
                    readTimeout = 30_000
                }
                try {
                    val gCode = getConn.responseCode
                    if (gCode !in 200..299) {
                        throw IllegalStateException("Drive bridge error ($gCode): ${readErrorBody(getConn)}")
                    }
                    getConn.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    getConn.disconnect()
                }
            } else if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                throw IllegalStateException("Drive bridge error ($code): ${readErrorBody(conn)}")
            }
        } finally {
            conn.disconnect()
        }

        val json = runCatching { JSONObject(responseBody) }.getOrElse {
            throw IllegalStateException("Invalid response from Apps Script. Make sure deployment is set to 'Anyone' and URL ends in /exec.")
        }
        if (!json.optBoolean("ok", false)) {
            throw IllegalStateException(json.optString("error").ifBlank { "Google Drive bridge request failed." })
        }
        return json
    }

    suspend fun testBridgeConnection(config: DriveBridgeConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val res = postToBridge(config, JSONObject().put("action", "ping"))
            res.optString("message").ifBlank { "Connected to Academy Google Drive!" }
        }
    }

    suspend fun uploadVideoViaBridge(
        context: Context,
        config: DriveBridgeConfig,
        picked: PickedVideoInfo,
        doubtId: String,
        onProgress: (Int) -> Unit
    ): Result<UploadedDriveVideo> = withContext(Dispatchers.IO) {
        var tempFile: File? = null
        runCatching {
            val totalBytes: Long
            val inputStreamProvider: () -> BufferedInputStream
            if (picked.sizeBytes > 0L) {
                totalBytes = picked.sizeBytes
                inputStreamProvider = {
                    val stream = context.contentResolver.openInputStream(picked.uri)
                        ?: throw IllegalStateException("Cannot read selected video file.")
                    BufferedInputStream(stream)
                }
            } else {
                val dir = File(context.cacheDir, "video_upload").apply { mkdirs() }
                val tmp = File(dir, "tmp_${System.currentTimeMillis()}.mp4")
                tempFile = tmp
                var copied = 0L
                context.contentResolver.openInputStream(picked.uri)?.use { input ->
                    FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            copied += r
                            if (copied > MAX_VIDEO_BYTES) {
                                throw IllegalArgumentException("Video exceeds the 500 MB limit.")
                            }
                            out.write(buf, 0, r)
                        }
                    }
                } ?: throw IllegalStateException("Cannot read selected video file.")
                totalBytes = copied
                inputStreamProvider = { BufferedInputStream(FileInputStream(tmp)) }
            }

            require(totalBytes in 1L..MAX_VIDEO_BYTES) {
                "Video must be between 1 byte and 500 MB."
            }

            val uploadName = "doubt_${doubtId.take(12)}_${picked.fileName}".take(140)
            val initJson = postToBridge(
                config,
                JSONObject()
                    .put("action", "init")
                    .put("fileName", uploadName)
                    .put("mimeType", picked.mimeType)
                    .put("totalBytes", totalBytes)
            )
            val sessionUrl = initJson.getString("uploadUrl")

            var uploadedBytes = 0L
            var createdFileId = ""
            val chunkBuf = ByteArray(CHUNK_BYTES)

            inputStreamProvider().use { input ->
                while (uploadedBytes < totalBytes) {
                    var filled = 0
                    while (filled < CHUNK_BYTES && (uploadedBytes + filled) < totalBytes) {
                        val read = input.read(chunkBuf, filled, CHUNK_BYTES - filled)
                        if (read <= 0) break
                        filled += read
                    }
                    if (filled <= 0) break
                    val start = uploadedBytes
                    val end = uploadedBytes + filled - 1

                    val putConn = (URL(sessionUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "PUT"
                        doOutput = true
                        setFixedLengthStreamingMode(filled)
                        setRequestProperty("Content-Type", picked.mimeType)
                        setRequestProperty("Content-Range", "bytes $start-$end/$totalBytes")
                        connectTimeout = 30_000
                        readTimeout = 60_000
                    }
                    try {
                        putConn.outputStream.use { out -> out.write(chunkBuf, 0, filled) }
                        val code = putConn.responseCode
                        when (code) {
                            308 -> {
                                uploadedBytes += filled
                                onProgress(((uploadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99))
                            }
                            in 200..299 -> {
                                val body = putConn.inputStream.bufferedReader().use { it.readText() }
                                createdFileId = JSONObject(body).getString("id")
                                uploadedBytes += filled
                                onProgress(100)
                                break
                            }
                            else -> {
                                throw IllegalStateException("Upload chunk failed ($code): ${readErrorBody(putConn)}")
                            }
                        }
                    } finally {
                        putConn.disconnect()
                    }
                }
            }

            require(createdFileId.isNotBlank()) { "Google Drive upload finished without returning a file ID." }
            val finishJson = postToBridge(
                config,
                JSONObject()
                    .put("action", "finish")
                    .put("fileId", createdFileId)
            )
            val viewUrl = finishJson.optString("viewUrl").ifBlank { viewLinkUrl(createdFileId) }

            UploadedDriveVideo(
                fileId = createdFileId,
                viewUrl = viewUrl,
                fileName = picked.fileName,
                mimeType = picked.mimeType,
                sizeBytes = totalBytes
            )
        }.also {
            runCatching { tempFile?.delete() }
        }
    }

    suspend fun deleteVideoViaBridge(
        config: DriveBridgeConfig,
        fileId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(fileId.isNotBlank()) { "Missing Drive file ID." }
            postToBridge(
                config,
                JSONObject()
                    .put("action", "delete")
                    .put("fileId", fileId)
            )
            Unit
        }
    }

    const val APPS_SCRIPT_SETUP_CODE = """const FOLDER_NAME = "Anadkat Academy Doubt Videos";
function jsonOut(o){return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);}
function getOrCreateFolderId(){
  const it=DriveApp.getFoldersByName(FOLDER_NAME);
  while(it.hasNext()){const f=it.next();if(!f.isTrashed())return f.getId();}
  return DriveApp.createFolder(FOLDER_NAME).getId();
}
function doPost(e){
  try{
    const b=JSON.parse((e&&e.postData&&e.postData.contents)||"{}");
    const sec=PropertiesService.getScriptProperties().getProperty("BRIDGE_SECRET")||"";
    if(!sec||sec.length<12)return jsonOut({ok:false,error:"Set BRIDGE_SECRET in Script Properties."});
    if(b.secret!==sec)return jsonOut({ok:false,error:"Unauthorized secret."});
    const t=ScriptApp.getOAuthToken(),a=String(b.action||"");
    if(a==="ping")return jsonOut({ok:true,folderId:getOrCreateFolderId(),message:"Connected to 5 TB Google Drive."});
    if(a==="init"){
      const n=String(b.fileName||("doubt_"+Date.now()+".mp4")).slice(0,140),m=String(b.mimeType||"video/mp4"),len=Number(b.totalBytes||0);
      if(len<=0||len>524288000)return jsonOut({ok:false,error:"Video must be 1B-500MB."});
      const r=UrlFetchApp.fetch("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id",{method:"post",contentType:"application/json; charset=UTF-8",headers:{Authorization:"Bearer "+t,"X-Upload-Content-Type":m,"X-Upload-Content-Length":String(len)},payload:JSON.stringify({name:n,parents:[getOrCreateFolderId()]}),muteHttpExceptions:true});
      if(r.getResponseCode()<200||r.getResponseCode()>=300)return jsonOut({ok:false,error:"Init failed: "+r.getContentText()});
      const h=r.getAllHeaders(),u=h.Location||h.location||"";
      return u?jsonOut({ok:true,uploadUrl:u}):jsonOut({ok:false,error:"Missing uploadUrl."});
    }
    if(a==="finish"){
      const id=String(b.fileId||"").trim();if(!id)return jsonOut({ok:false,error:"Missing fileId."});
      DriveApp.getFileById(id).setSharing(DriveApp.Access.ANYONE_WITH_LINK,DriveApp.Permission.VIEW);
      return jsonOut({ok:true,fileId:id,viewUrl:"https://drive.google.com/file/d/"+id+"/view"});
    }
    if(a==="delete"){
      const id=String(b.fileId||"").trim();if(!id)return jsonOut({ok:false,error:"Missing fileId."});
      const d=UrlFetchApp.fetch("https://www.googleapis.com/drive/v3/files/"+encodeURIComponent(id),{method:"delete",headers:{Authorization:"Bearer "+t},muteHttpExceptions:true});
      const dc=d.getResponseCode();
      return (dc===200||dc===204||dc===404)?jsonOut({ok:true,deleted:true}):jsonOut({ok:false,error:"Delete failed ("+dc+")"});
    }
    return jsonOut({ok:false,error:"Unknown action"});
  }catch(err){return jsonOut({ok:false,error:String(err&&err.message?err.message:err)});}
}
function authorizeDriveOnce(){return getOrCreateFolderId();}"""
}
