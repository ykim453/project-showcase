package com.example.scrollstop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsPacketCodecTest {

    @Test
    fun parsesInstagramQueryAndBuildsNxDomainResponse() {
        val raw = DnsPacketCodec.buildTestIpv4UdpDnsQuery("i.instagram.com", qType = 1)
        val parsed = DnsPacketCodec.parseIpv4UdpDnsQuery(raw, raw.size)

        assertNotNull(parsed)
        assertEquals("i.instagram.com", parsed!!.queryDomain)
        assertEquals("A", parsed.queryTypeName)

        val nxDns = DnsPacketCodec.buildNxDomainDnsResponse(parsed)
        // QR = 1 (bit 7 of byte 2), RCODE = 3 (low nibble of byte 3)
        assertTrue((nxDns[2].toInt() and 0x80) != 0)
        assertEquals(3, nxDns[3].toInt() and 0x0F)
        // Transaction ID preserved
        assertEquals(parsed.dnsPayload[0], nxDns[0])
        assertEquals(parsed.dnsPayload[1], nxDns[1])

        val wrapped = DnsPacketCodec.wrapDnsResponseInIpv4Udp(parsed, nxDns)
        assertEquals(4, (wrapped[0].toInt() ushr 4) and 0x0F)
        assertEquals(17, wrapped[9].toInt() and 0xFF)
        assertEquals(0, DnsPacketCodec.ipv4HeaderChecksum(wrapped, 20).let {
            // Recompute checksum over full header including checksum field -> should yield 0
            var sum = 0
            for (i in 0 until 20 step 2) {
                sum += DnsPacketCodec.readUInt16(wrapped, i)
            }
            while ((sum ushr 16) != 0) sum = (sum and 0xFFFF) + (sum ushr 16)
            sum.inv() and 0xFFFF
        })
    }

    @Test
    fun domainMatcherBlocksSubdomainsAndAllowsUnrelatedDomains() {
        val rules = BlockRuleStore.defaultGroups
        val igHit = BlockRuleStore.matchBlockedRule("graph.instagram.com", rules, blockAllSocial = false)
        assertNotNull(igHit)
        assertEquals("Instagram", igHit!!.name)

        val ttHit = BlockRuleStore.matchBlockedRule("api16-normal-c.tiktokv.com", rules, blockAllSocial = false)
        assertNotNull(ttHit)
        assertEquals("TikTok", ttHit!!.name)

        val allowed = BlockRuleStore.matchBlockedRule("developer.android.com", rules, blockAllSocial = false)
        assertNull(allowed)

        // Sleep mode blocks even disabled social rules
        val sleepReddit = BlockRuleStore.matchBlockedRule("old.reddit.com", rules, blockAllSocial = true)
        assertNotNull(sleepReddit)
        assertEquals("Reddit", sleepReddit!!.name)
    }
}
