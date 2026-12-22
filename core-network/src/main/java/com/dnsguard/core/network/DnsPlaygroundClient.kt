package com.dnsguard.core.network

import com.dnsguard.core.DnsPlaygroundResult
import com.dnsguard.core.DnsProvider
import com.dnsguard.core.DnsRecordType
import com.dnsguard.core.DomainNormalizer
import com.dnsguard.core.FilterDecision
import java.io.ByteArrayOutputStream

/**
 * Executes real RFC 8484 DNS-over-HTTPS queries for A, AAAA, MX, TXT, CNAME, NS, and SOA records.
 */
class DnsPlaygroundClient(private val dohClient: DohClient = DohClient()) {

    suspend fun lookup(
        rawDomain: String,
        recordType: DnsRecordType,
        provider: DnsProvider,
        filterDecision: FilterDecision? = null
    ): DnsPlaygroundResult {
        val normalized = DomainNormalizer.normalize(rawDomain)
            ?: return DnsPlaygroundResult(
                domain = rawDomain,
                recordType = recordType,
                resolverName = provider.name,
                answers = emptyList(),
                latencyMs = 0L,
                filterDecision = filterDecision,
                error = "Invalid domain name."
            )

        val query = buildDnsQuery(normalized, recordType.code)
        val res = dohClient.query(provider.endpoint, query)
        val bytes = res.responseBytes
            ?: return DnsPlaygroundResult(
                domain = normalized,
                recordType = recordType,
                resolverName = provider.name,
                answers = emptyList(),
                latencyMs = res.latencyMs,
                filterDecision = filterDecision,
                error = res.error ?: "DNS query failed."
            )

        val answers = parseAnswerSummaries(bytes)
        return DnsPlaygroundResult(
            domain = normalized,
            recordType = recordType,
            resolverName = provider.name,
            answers = answers,
            latencyMs = res.latencyMs,
            filterDecision = filterDecision,
            error = if (answers.isEmpty()) "No answer records returned (NOERROR/empty or NXDOMAIN)." else null
        )
    }

    private fun buildDnsQuery(domain: String, qtype: Int): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(0x2A); out.write(0x1B) // TxID
        out.write(0x01); out.write(0x00) // RD=1
        out.write(0x00); out.write(0x01) // QDCOUNT=1
        out.write(ByteArray(6))          // AN/NS/AR=0
        domain.split('.').forEach { label ->
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00)
        out.write((qtype ushr 8) and 0xFF); out.write(qtype and 0xFF)
        out.write(0x00); out.write(0x01) // QCLASS IN
        return out.toByteArray()
    }

    private fun parseAnswerSummaries(data: ByteArray): List<String> {
        if (data.size < 12) return emptyList()
        val qdCount = u16(data, 4)
        val anCount = u16(data, 6)
        var offset = 12
        repeat(qdCount) {
            offset = skipName(data, offset)
            if (offset < 0 || offset + 4 > data.size) return emptyList()
            offset += 4
        }

        val out = mutableListOf<String>()
        repeat(anCount) {
            offset = skipName(data, offset)
            if (offset < 0 || offset + 10 > data.size) return out
            val type = u16(data, offset)
            val ttl = ((data[offset + 4].toLong() and 0xFF) shl 24) or
                ((data[offset + 5].toLong() and 0xFF) shl 16) or
                ((data[offset + 6].toLong() and 0xFF) shl 8) or
                (data[offset + 7].toLong() and 0xFF)
            val rdLen = u16(data, offset + 8)
            val rdataStart = offset + 10
            if (rdataStart + rdLen > data.size) return out

            val formatted = when (type) {
                1 -> if (rdLen == 4) (0..3).joinToString(".") { (data[rdataStart + it].toInt() and 0xFF).toString() } else "invalid-A"
                28 -> if (rdLen == 16) (0 until 16 step 2).joinToString(":") {
                    u16(data, rdataStart + it).toString(16)
                } else "invalid-AAAA"
                16 -> if (rdLen > 1) String(data, rdataStart + 1, rdLen - 1, Charsets.UTF_8) else ""
                else -> "TYPE$type ($rdLen bytes)"
            }
            out.add("$formatted (TTL ${ttl}s)")
            offset = rdataStart + rdLen
        }
        return out
    }

    private fun skipName(data: ByteArray, start: Int): Int {
        var i = start
        var steps = 0
        while (i < data.size && steps < 128) {
            val len = data[i].toInt() and 0xFF
            if (len == 0) return i + 1
            if ((len and 0xC0) == 0xC0) return i + 2
            i += 1 + len
            steps++
        }
        return -1
    }

    private fun u16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
}
