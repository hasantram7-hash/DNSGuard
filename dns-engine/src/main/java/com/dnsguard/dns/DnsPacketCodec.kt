package com.dnsguard.dns

import com.dnsguard.core.BlockResponseMode
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

data class ParsedDnsPacket(
    val ipVersion: Int, // 4 or 6
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val dnsPayload: ByteArray,
    val qname: String,
    val qtype: Int,
    val qclass: Int,
    val questionEndOffset: Int
) {
    val qtypeLabel: String
        get() = when (qtype) {
            1 -> "A"
            28 -> "AAAA"
            5 -> "CNAME"
            16 -> "TXT"
            15 -> "MX"
            33 -> "SRV"
            64 -> "SVCB"
            65 -> "HTTPS"
            else -> "TYPE$qtype"
        }

    val cacheKey: String
        get() = "$qname|$qtype|$qclass"
}

/**
 * Bounds-checked IPv4/IPv6 + UDP DNS packet parser and response builder.
 * Drops malformed packets cleanly without throwing unchecked exceptions.
 */
object DnsPacketCodec {
    private const val PROTO_UDP = 17
    private const val DNS_PORT = 53
    private const val MAX_DNS_PAYLOAD = 4096

    fun parseUdpDnsRequest(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 28 || length > packet.size) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        return when (version) {
            4 -> parseIpv4Udp(packet, length)
            6 -> parseIpv6Udp(packet, length)
            else -> null
        }
    }

    private fun parseIpv4Udp(packet: ByteArray, length: Int): ParsedDnsPacket? {
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != PROTO_UDP) return null

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)
        return parseUdpAndDns(packet, length, ihl, 4, srcIp, dstIp)
    }

    private fun parseIpv6Udp(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 48) return null
        val nextHeader = packet[6].toInt() and 0xFF
        if (nextHeader != PROTO_UDP) return null

        val srcIp = packet.copyOfRange(8, 24)
        val dstIp = packet.copyOfRange(24, 40)
        return parseUdpAndDns(packet, length, 40, 6, srcIp, dstIp)
    }

    private fun parseUdpAndDns(
        packet: ByteArray,
        length: Int,
        udpOffset: Int,
        ipVersion: Int,
        srcIp: ByteArray,
        dstIp: ByteArray
    ): ParsedDnsPacket? {
        val srcPort = readU16(packet, udpOffset)
        val dstPort = readU16(packet, udpOffset + 2)
        val udpLen = readU16(packet, udpOffset + 4)
        if (dstPort != DNS_PORT || udpLen < 20 || udpOffset + udpLen > length) return null

        val dnsOffset = udpOffset + 8
        val dnsLen = udpLen - 8
        if (dnsLen < 12 || dnsLen > MAX_DNS_PAYLOAD) return null

        val dnsPayload = packet.copyOfRange(dnsOffset, dnsOffset + dnsLen)
        val qr = (dnsPayload[2].toInt() ushr 7) and 0x1
        val qdCount = readU16(dnsPayload, 4)
        if (qr != 0 || qdCount < 1) return null

        val (qname, afterName) = readQname(dnsPayload, 12) ?: return null
        if (afterName + 4 > dnsPayload.size) return null

        val qtype = readU16(dnsPayload, afterName)
        val qclass = readU16(dnsPayload, afterName + 2)
        return ParsedDnsPacket(
            ipVersion = ipVersion,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            qname = qname,
            qtype = qtype,
            qclass = qclass,
            questionEndOffset = afterName + 4
        )
    }

    fun buildBlockedDnsPayload(request: ParsedDnsPacket, mode: BlockResponseMode): ByteArray {
        val out = ByteArrayOutputStream()
        val req = request.dnsPayload
        // Header: copy TxID
        out.write(req[0].toInt())
        out.write(req[1].toInt())

        val rd = req[2].toInt() and 0x01
        out.write(0x80 or rd) // QR=1, Opcode=0, AA=0, TC=0, RD copied

        val answerCount: Int
        val rcode: Int
        if (mode == BlockResponseMode.NXDOMAIN) {
            rcode = 3 // NXDOMAIN
            answerCount = 0
        } else if (request.qtype == 1 || request.qtype == 28) {
            rcode = 0 // NOERROR with sinkhole IP
            answerCount = 1
        } else {
            rcode = 0 // NOERROR empty answer
            answerCount = 0
        }

        out.write(0x80 or rcode) // RA=1, Z=0, RCODE
        out.write(0x00); out.write(0x01) // QDCOUNT = 1
        out.write(0x00); out.write(answerCount) // ANCOUNT
        out.write(0x00); out.write(0x00) // NSCOUNT = 0
        out.write(0x00); out.write(0x00) // ARCOUNT = 0

        // Copy Question section verbatim
        out.write(req, 12, request.questionEndOffset - 12)

        if (answerCount == 1) {
            out.write(0xC0); out.write(0x0C) // Compression pointer to offset 12
            if (request.qtype == 1) {
                out.write(0x00); out.write(0x01) // TYPE A
                out.write(0x00); out.write(0x01) // CLASS IN
                out.write(0x00); out.write(0x00); out.write(0x00); out.write(60) // TTL 60s
                out.write(0x00); out.write(0x04) // RDLENGTH 4
                out.write(byteArrayOf(0, 0, 0, 0)) // 0.0.0.0
            } else {
                out.write(0x00); out.write(0x1C) // TYPE AAAA
                out.write(0x00); out.write(0x01) // CLASS IN
                out.write(0x00); out.write(0x00); out.write(0x00); out.write(60) // TTL 60s
                out.write(0x00); out.write(0x10) // RDLENGTH 16
                out.write(ByteArray(16)) // ::
            }
        }
        return out.toByteArray()
    }

    fun wrapDnsResponseInIpUdp(request: ParsedDnsPacket, dnsResponse: ByteArray): ByteArray {
        val udpLen = 8 + dnsResponse.size
        return if (request.ipVersion == 4) {
            val totalLen = 20 + udpLen
            val buf = ByteBuffer.allocate(totalLen)
            buf.put(0x45.toByte()) // IPv4, IHL=5
            buf.put(0x00.toByte()) // DSCP/ECN
            buf.putShort(totalLen.toShort())
            buf.putShort(0) // ID
            buf.putShort(0) // Flags/Fragment
            buf.put(64.toByte()) // TTL
            buf.put(PROTO_UDP.toByte())
            buf.putShort(0) // Checksum placeholder
            buf.put(request.dstIp) // Swap src/dst
            buf.put(request.srcIp)
            val ipBytes = buf.array()
            val csum = ipv4HeaderChecksum(ipBytes, 20)
            ipBytes[10] = ((csum ushr 8) and 0xFF).toByte()
            ipBytes[11] = (csum and 0xFF).toByte()

            buf.putShort(request.dstPort.toShort())
            buf.putShort(request.srcPort.toShort())
            buf.putShort(udpLen.toShort())
            buf.putShort(0) // UDP checksum optional on IPv4
            buf.put(dnsResponse)
            ipBytes
        } else {
            val totalLen = 40 + udpLen
            val buf = ByteBuffer.allocate(totalLen)
            buf.putInt(0x60000000) // IPv6 version 6
            buf.putShort(udpLen.toShort())
            buf.put(PROTO_UDP.toByte())
            buf.put(64.toByte()) // Hop limit
            buf.put(request.dstIp)
            buf.put(request.srcIp)
            buf.putShort(request.dstPort.toShort())
            buf.putShort(request.srcPort.toShort())
            buf.putShort(udpLen.toShort())
            buf.putShort(0) // Checksum placeholder
            buf.put(dnsResponse)
            val pkt = buf.array()
            val csum = ipv6UdpChecksum(pkt, udpLen)
            pkt[46] = ((csum ushr 8) and 0xFF).toByte()
            pkt[47] = (csum and 0xFF).toByte()
            pkt
        }
    }

    private fun readQname(data: ByteArray, startOffset: Int): Pair<String, Int>? {
        val labels = mutableListOf<String>()
        var offset = startOffset
        var steps = 0
        while (offset < data.size && steps < 128) {
            val len = data[offset].toInt() and 0xFF
            if (len == 0) {
                return if (labels.isEmpty()) null else labels.joinToString(".") to (offset + 1)
            }
            if ((len and 0xC0) != 0) return null // Reject pointers in question QNAME
            if (offset + 1 + len > data.size) return null
            val label = String(data, offset + 1, len, Charsets.US_ASCII)
            labels.add(label)
            offset += 1 + len
            steps++
        }
        return null
    }

    private fun readU16(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
    }

    private fun ipv4HeaderChecksum(header: ByteArray, length: Int): Int {
        var sum = 0
        var i = 0
        while (i < length) {
            sum += readU16(header, i)
            i += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }

    private fun ipv6UdpChecksum(packet: ByteArray, udpLen: Int): Int {
        var sum = 0
        // Src + Dst IPv6 (32 bytes at offset 8..39)
        for (i in 8 until 40 step 2) {
            sum += readU16(packet, i)
        }
        sum += udpLen
        sum += PROTO_UDP
        val udpEnd = 40 + udpLen
        var i = 40
        while (i + 1 < udpEnd) {
            sum += readU16(packet, i)
            i += 2
        }
        if (i < udpEnd) {
            sum += (packet[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val res = sum.inv() and 0xFFFF
        return if (res == 0) 0xFFFF else res
    }
}
