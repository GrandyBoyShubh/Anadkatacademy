package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Configurable endpoint settings for the Team Office Attachment API.
 * Never hardcode real credentials in source code — enter Base URL & Auth Token
 * via Admin settings or Secrets (.env.example placeholders).
 */
data class TeamOfficeConfig(
    val baseUrl: String = "",
    val authToken: String = "",
    val workspaceId: String = ""
) {
    val isConfigured: Boolean
        get() = baseUrl.trim().startsWith("https://", ignoreCase = true) &&
            !baseUrl.contains("REPLACE_WITH_", ignoreCase = true) &&
            authToken.isNotBlank() &&
            !authToken.contains("REPLACE_WITH_", ignoreCase = true)
}

data class TeamOfficeAttachment(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val downloadUrl: String,
    val folder: String = "academy",
    val uploadedAtIso: String = ""
)

data class TeamOfficeUploadResult(
    val attachment: TeamOfficeAttachment?,
    val message: String,
    val connected: Boolean
)

/**
 * Clean, modular REST scaffold ready to connect to the Team Office Attachment API.
 * Uses standard HttpURLConnection on Dispatchers.IO with strict HTTPS validation and timeouts.
 */
class TeamOfficeApiService(
    private val configProvider: () -> TeamOfficeConfig
) {
    private val connectTimeoutMs = 15_000
    private val readTimeoutMs = 25_000

    private fun resolveValidBaseUrl(raw: String): String {
        val clean = raw.trim().trimEnd('/')
        require(clean.startsWith("https://", ignoreCase = true)) {
            "Team Office API Base URL must start with https://"
        }
        val uri = java.net.URI(clean)
        val host = uri.host?.lowercase().orEmpty()
        require(host.isNotBlank() && host != "localhost" && host != "127.0.0.1") {
            "Invalid Team Office API host."
        }
        return clean
    }

    suspend fun checkHealth(): Result<String> = withContext(Dispatchers.IO) {
        val cfg = configProvider()
        if (!cfg.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Team Office API is in scaffold mode. Add your HTTPS Base URL and Auth Token first.")
            )
        }
        runCatching {
            val base = resolveValidBaseUrl(cfg.baseUrl)
            val conn = (URL("$base/v1/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Authorization", "Bearer ${cfg.authToken.trim()}")
                if (cfg.workspaceId.isNotBlank()) {
                    setRequestProperty("X-Team-Office-Workspace", cfg.workspaceId.trim())
                }
            }
            try {
                val code = conn.responseCode
                if (code in 200..299) "Connected (HTTP $code)"
                else throw IllegalStateException("Team Office API responded with HTTP $code.")
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun listAttachments(folder: String = "academy"): Result<List<TeamOfficeAttachment>> =
        withContext(Dispatchers.IO) {
            val cfg = configProvider()
            if (!cfg.isConfigured) {
                return@withContext Result.success(emptyList())
            }
            runCatching {
                val base = resolveValidBaseUrl(cfg.baseUrl)
                val safeFolder = java.net.URLEncoder.encode(folder.ifBlank { "academy" }, "UTF-8")
                val conn = (URL("$base/v1/attachments?folder=$safeFolder").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = connectTimeoutMs
                    readTimeout = readTimeoutMs
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer ${cfg.authToken.trim()}")
                    if (cfg.workspaceId.isNotBlank()) {
                        setRequestProperty("X-Team-Office-Workspace", cfg.workspaceId.trim())
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("Failed to fetch Team Office attachments (HTTP $code).")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val arr = JSONObject(body).optJSONArray("items") ?: JSONArray()
                    List(arr.length()) { i ->
                        val o = arr.getJSONObject(i)
                        TeamOfficeAttachment(
                            id = o.optString("id"),
                            fileName = o.optString("fileName"),
                            mimeType = o.optString("mimeType", "application/octet-stream"),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            downloadUrl = o.optString("downloadUrl"),
                            folder = o.optString("folder", folder),
                            uploadedAtIso = o.optString("uploadedAt", "")
                        )
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun uploadMetadataAndBase64(
        fileName: String,
        mimeType: String,
        base64Data: String,
        sizeBytes: Long,
        folder: String = "academy"
    ): Result<TeamOfficeUploadResult> = withContext(Dispatchers.IO) {
        val cfg = configProvider()
        if (!cfg.isConfigured) {
            return@withContext Result.success(
                TeamOfficeUploadResult(
                    attachment = null,
                    connected = false,
                    message = "Scaffold ready — configure Team Office Base URL & Auth Token to enable remote uploads."
                )
            )
        }
        runCatching {
            val base = resolveValidBaseUrl(cfg.baseUrl)
            val payload = JSONObject().apply {
                put("fileName", fileName.take(150))
                put("mimeType", mimeType.ifBlank { "application/pdf" })
                put("sizeBytes", sizeBytes)
                put("folder", folder.ifBlank { "academy" })
                put("contentBase64", base64Data)
            }
            val conn = (URL("$base/v1/attachments").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${cfg.authToken.trim()}")
                if (cfg.workspaceId.isNotBlank()) {
                    setRequestProperty("X-Team-Office-Workspace", cfg.workspaceId.trim())
                }
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Upload rejected by Team Office API (HTTP $code).")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val o = JSONObject(body)
                TeamOfficeUploadResult(
                    attachment = TeamOfficeAttachment(
                        id = o.optString("id"),
                        fileName = o.optString("fileName", fileName),
                        mimeType = o.optString("mimeType", mimeType),
                        sizeBytes = o.optLong("sizeBytes", sizeBytes),
                        downloadUrl = o.optString("downloadUrl"),
                        folder = o.optString("folder", folder),
                        uploadedAtIso = o.optString("uploadedAt", "")
                    ),
                    connected = true,
                    message = "Uploaded to Team Office."
                )
            } finally {
                conn.disconnect()
            }
        }
    }
}
