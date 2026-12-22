package com.dnsguard.blocklists

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class BlocklistDownloadResult(
    val domains: List<String>,
    val error: String? = null
)

/**
 * Downloads remote domain lists strictly over HTTPS with a hard byte limit.
 */
class BlocklistDownloader(
    private val maxBytes: Long = 15L * 1024L * 1024L // 15 MB cap
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun fetchAndParse(url: String): BlocklistDownloadResult = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://")) {
            return@withContext BlocklistDownloadResult(
                emptyList(),
                "Only HTTPS blocklist URLs are allowed."
            )
        }

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DNSGuard-Android/1.0")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext BlocklistDownloadResult(
                        emptyList(),
                        "HTTP ${response.code}"
                    )
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("application/octet-stream") && url.endsWith(".apk")) {
                    return@withContext BlocklistDownloadResult(
                        emptyList(),
                        "Executable file types are rejected."
                    )
                }
                val body = response.body ?: return@withContext BlocklistDownloadResult(
                    emptyList(),
                    "Empty response body."
                )
                val len = body.contentLength()
                if (len > maxBytes) {
                    return@withContext BlocklistDownloadResult(
                        emptyList(),
                        "Blocklist exceeds 15 MB safety limit."
                    )
                }
                val rawText = body.source().use { source ->
                    source.request(maxBytes + 1)
                    if (source.buffer.size > maxBytes) {
                        return@withContext BlocklistDownloadResult(
                            emptyList(),
                            "Blocklist exceeded 15 MB safety limit."
                        )
                    }
                    source.readUtf8()
                }
                val parsed = HostsParser.parse(rawText)
                if (parsed.isEmpty()) {
                    BlocklistDownloadResult(emptyList(), "No valid domain entries detected.")
                } else {
                    BlocklistDownloadResult(parsed, null)
                }
            }
        } catch (e: IOException) {
            BlocklistDownloadResult(emptyList(), e.message ?: "Download failed")
        }
    }
}
