package com.example.scrollstop

data class ParsedDnsPacket(
    val ipHeaderLen: Int,
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val dnsPayload: ByteArray,
    val queryDomain: String,
    val queryType: Int,
    val questionEndOffsetInDns: Int
) {
    val queryTypeName: String
        get() = when (queryType) {
            1 -> "A"
            28 -> "AAAA"
            65 -> "HTTPS"
            64 -> "SVCB"
            5 -> "CNAME"
            16 -> "TXT"
            else -> "TYPE$queryType"
        }
}

object DnsPacketCodec {

    fun parseIpv4UdpDnsQuery(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 20 + 8 + 12) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ipHeaderLen = (packet[0].toInt() and 0x0F) * 4
        if (ipHeaderLen < 20 || length < ipHeaderLen + 8 + 12) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP only

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val udpStart = ipHeaderLen
        val srcPort = readUInt16(packet, udpStart)
        val dstPort = readUInt16(packet, udpStart + 2)
        if (dstPort != 53) return null

        val udpLen = readUInt16(packet, udpStart + 4)
        val dnsStart = udpStart + 8
        val dnsEnd = (udpStart + udpLen).coerceAtMost(length)
        if (dnsEnd - dnsStart < 12) return null

        val dns = packet.copyOfRange(dnsStart, dnsEnd)
        val flags = readUInt16(dns, 2)
        val isResponse = (flags and 0x8000) != 0
        if (isResponse) return null

        val qdCount = readUInt16(dns, 4)
        if (qdCount < 1) return null

        val parsedQ = parseQuestionDomain(dns, 12) ?: return null
        val (domain, endOffset, qType) = parsedQ
        if (domain.isBlank()) return null

        return ParsedDnsPacket(
            ipHeaderLen = ipHeaderLen,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dns,
            queryDomain = domain.lowercase(),
            queryType = qType,
            questionEndOffsetInDns = endOffset
        )
    }

    fun buildNxDomainDnsResponse(parsed: ParsedDnsPacket): ByteArray {
        val dns = parsed.dnsPayload
        val qEnd = parsed.questionEndOffsetInDns.coerceAtMost(dns.size)
        val resp = ByteArray(qEnd)
        // Copy Transaction ID
        resp[0] = dns[0]
        resp[1] = dns[1]
        // Flags: QR=1, RD=1 (copy), RA=1, RCODE=3 (NXDOMAIN) -> 0x8183
        val rdBit = dns[2].toInt() and 0x01
        resp[2] = (0x80 or rdBit).toByte()
        resp[3] = 0x83.toByte()
        // QDCOUNT = 1, ANCOUNT = 0, NSCOUNT = 0, ARCOUNT = 0
        resp[4] = 0x00; resp[5] = 0x01
        resp[6] = 0x00; resp[7] = 0x00
        resp[8] = 0x00; resp[9] = 0x00
        resp[10] = 0x00; resp[11] = 0x00
        // Copy original Question section
        System.arraycopy(dns, 12, resp, 12, qEnd - 12)
        return resp
    }

    fun wrapDnsResponseInIpv4Udp(original: ParsedDnsPacket, dnsResponse: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val totalLen = ipHeaderLen + udpHeaderLen + dnsResponse.size
        val out = ByteArray(totalLen)

        // IPv4 Header
        out[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
        out[1] = 0x00
        writeUInt16(out, 2, totalLen)
        writeUInt16(out, 4, (System.nanoTime() and 0xFFFF).toInt())
        writeUInt16(out, 6, 0x4000) // Don't fragment
        out[8] = 64.toByte() // TTL
        out[9] = 17.toByte() // UDP
        // Swap src and dst IP
        System.arraycopy(original.dstIp, 0, out, 12, 4)
        System.arraycopy(original.srcIp, 0, out, 16, 4)
        val checksum = ipv4HeaderChecksum(out, ipHeaderLen)
        writeUInt16(out, 10, checksum)

        // UDP Header (swap src and dst ports)
        val udpStart = ipHeaderLen
        writeUInt16(out, udpStart, original.dstPort)
        writeUInt16(out, udpStart + 2, original.srcPort)
        writeUInt16(out, udpStart + 4, udpHeaderLen + dnsResponse.size)
        writeUInt16(out, udpStart + 6, 0) // Optional checksum = 0 for IPv4 UDP

        // DNS Response payload
        System.arraycopy(dnsResponse, 0, out, udpStart + udpHeaderLen, dnsResponse.size)
        return out
    }

    fun buildTestIpv4UdpDnsQuery(domain: String, qType: Int = 1): ByteArray {
        val labels = domain.trim('.').split('.')
        val qBytes = mutableListOf<Byte>()
        for (label in labels) {
            val b = label.toByteArray(Charsets.US_ASCII)
            qBytes.add(b.size.toByte())
            qBytes.addAll(b.toList())
        }
        qBytes.add(0)
        qBytes.add(((qType ushr 8) and 0xFF).toByte())
        qBytes.add((qType and 0xFF).toByte())
        qBytes.add(0); qBytes.add(1) // QCLASS IN

        val dns = ByteArray(12 + qBytes.size)
        dns[0] = 0x12; dns[1] = 0x34 // Transaction ID
        dns[2] = 0x01; dns[3] = 0x00 // Standard query, RD=1
        dns[4] = 0x00; dns[5] = 0x01 // QDCOUNT = 1
        for (i in qBytes.indices) dns[12 + i] = qBytes[i]

        val parsedMock = ParsedDnsPacket(
            ipHeaderLen = 20,
            srcIp = byteArrayOf(10, 111.toByte(), 222.toByte(), 2),
            dstIp = byteArrayOf(10, 111.toByte(), 222.toByte(), 1),
            srcPort = 53,
            dstPort = 54321,
            dnsPayload = dns,
            queryDomain = domain,
            queryType = qType,
            questionEndOffsetInDns = dns.size
        )
        return wrapDnsResponseInIpv4Udp(parsedMock, dns)
    }

    private fun parseQuestionDomain(dns: ByteArray, start: Int): Triple<String, Int, Int>? {
        val labels = mutableListOf<String>()
        var idx = start
        var safety = 0
        while (idx < dns.size && safety < 128) {
            val len = dns[idx].toInt() and 0xFF
            if (len == 0) {
                idx += 1
                break
            }
            if ((len and 0xC0) == 0xC0) {
                // Unexpected pointer inside question; skip safely
                return null
            }
            idx += 1
            if (idx + len > dns.size) return null
            labels.add(String(dns, idx, len, Charsets.US_ASCII))
            idx += len
            safety++
        }
        if (idx + 4 > dns.size || labels.isEmpty()) return null
        val qType = readUInt16(dns, idx)
        return Triple(labels.joinToString("."), idx + 4, qType)
    }

    fun ipv4HeaderChecksum(buf: ByteArray, headerLen: Int): Int {
        var sum = 0
        var i = 0
        while (i < headerLen) {
            if (i == 10) { i += 2; continue } // skip checksum field
            sum += readUInt16(buf, i)
            i += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }

    fun readUInt16(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)
    }

    private fun writeUInt16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }
}
