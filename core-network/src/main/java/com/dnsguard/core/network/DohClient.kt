package com.dnsguard.core.network

import com.dnsguard.core.DnsProtocol
import com.dnsguard.core.DnsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.Socket
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

data class UpstreamDnsResult(
    val responseBytes: ByteArray?,
    val latencyMs: Long,
    val error: String? = null
)

/**
 * RFC 8484 DNS-over-HTTPS client using standard Android/OkHttp TLS certificate validation.
 * Supports socket protection callbacks so traffic never loops back into the local VPN TUN.
 */
class DohClient(
    timeoutSeconds: Long = 5L,
    private val protectSocket: ((Socket) -> Boolean)? = null
) {
    private val dnsMessageMediaType = "application/dns-message".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
        .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
        .writeTimeout(timeoutSeconds, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .socketFactory(object : SocketFactory() {
            private val delegate = getDefault()
            override fun createSocket(): Socket = delegate.createSocket().also { protect(it) }
            override fun createSocket(host: String?, port: Int): Socket =
                delegate.createSocket(host, port).also { protect(it) }
            override fun createSocket(
                host: String?,
                port: Int,
                localHost: java.net.InetAddress?,
                localPort: Int
            ): Socket = delegate.createSocket(host, port, localHost, localPort).also { protect(it) }
            override fun createSocket(host: java.net.InetAddress?, port: Int): Socket =
                delegate.createSocket(host, port).also { protect(it) }
            override fun createSocket(
                address: java.net.InetAddress?,
                port: Int,
                localAddress: java.net.InetAddress?,
                localPort: Int
            ): Socket = delegate.createSocket(address, port, localAddress, localPort).also { protect(it) }

            private fun protect(socket: Socket) {
                protectSocket?.invoke(socket)
            }
        })
        .build()

    suspend fun query(endpointUrl: String, rawDnsQuery: ByteArray): UpstreamDnsResult =
        withContext(Dispatchers.IO) {
            if (!endpointUrl.startsWith("https://")) {
                return@withContext UpstreamDnsResult(
                    responseBytes = null,
                    latencyMs = 0L,
                    error = "Only HTTPS DNS-over-HTTPS endpoints are permitted."
                )
            }

            val startNs = System.nanoTime()
            val request = Request.Builder()
                .url(endpointUrl)
                .header("Accept", "application/dns-message")
                .post(rawDnsQuery.toRequestBody(dnsMessageMediaType))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                    if (!response.isSuccessful) {
                        return@withContext UpstreamDnsResult(
                            responseBytes = null,
                            latencyMs = elapsedMs,
                            error = "HTTP ${response.code}"
                        )
                    }
                    val bodyBytes = response.body?.bytes()
                    if (bodyBytes == null || bodyBytes.size < 12) {
                        return@withContext UpstreamDnsResult(
                            responseBytes = null,
                            latencyMs = elapsedMs,
                            error = "Invalid DNS response payload"
                        )
                    }
                    UpstreamDnsResult(responseBytes = bodyBytes, latencyMs = elapsedMs)
                }
            } catch (e: IOException) {
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                UpstreamDnsResult(
                    responseBytes = null,
                    latencyMs = elapsedMs,
                    error = e.message ?: "Network error"
                )
            }
        }

    /**
     * Sends a real minimal A-record probe query for "example.com" to verify reachability & latency.
     */
    suspend fun testProvider(provider: DnsProvider): UpstreamDnsResult {
        if (provider.protocol != DnsProtocol.DOH) {
            return UpstreamDnsResult(
                responseBytes = null,
                latencyMs = 0L,
                error = "DoT hostname probe requires TLS socket testing; use DoH for local VPN forwarding."
            )
        }
        return query(provider.endpoint, buildExampleComProbeQuery())
    }

    private fun buildExampleComProbeQuery(): ByteArray {
        return byteArrayOf(
            0x12, 0x34,             // Transaction ID
            0x01, 0x00,             // Recursion desired
            0x00, 0x01,             // QDCOUNT = 1
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            7, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(),
            'm'.code.toByte(), 'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00,                   // End of QNAME
            0x00, 0x01,             // QTYPE = A
            0x00, 0x01              // QCLASS = IN
        )
    }
}
