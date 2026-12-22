package com.dnsguard.dns

import com.dnsguard.core.FilterDecisionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainFilterEngineTest {

    @Test
    fun exactAndSubdomainBlockingWorks() {
        val engine = DomainFilterEngine(
            FilterRuleSnapshot(
                blocklistDomains = mapOf("ads.example.com" to "StevenBlack Unified Hosts")
            )
        )

        val exact = engine.evaluate("ads.example.com")
        assertTrue(exact.isBlocked)
        assertEquals(FilterDecisionType.BLOCKED_BY_BLOCKLIST, exact.type)
        assertEquals("StevenBlack Unified Hosts", exact.sourceName)

        val sub = engine.evaluate("tracker.ads.example.com.")
        assertTrue(sub.isBlocked)
        assertEquals("ads.example.com", sub.matchedRule)

        val unrelated = engine.evaluate("advertising-news.org")
        assertFalse(unrelated.isBlocked)
    }

    @Test
    fun whitelistOverridesBlacklistAndBlocklist() {
        val engine = DomainFilterEngine(
            FilterRuleSnapshot(
                whitelist = mapOf("safe.ads.example.com" to "User whitelist"),
                blacklist = mapOf("ads.example.com" to "User blacklist"),
                blocklistDomains = mapOf("example.com" to "Test List")
            )
        )

        val allowed = engine.evaluate("safe.ads.example.com")
        assertFalse(allowed.isBlocked)
        assertEquals(FilterDecisionType.ALLOWED_BY_WHITELIST, allowed.type)

        val blocked = engine.evaluate("other.ads.example.com")
        assertTrue(blocked.isBlocked)
        assertEquals(FilterDecisionType.BLOCKED_BY_BLACKLIST, blocked.type)
    }

    @Test
    fun temporaryAllowExpiresCleanly() {
        var now = 1_000L
        val engine = DomainFilterEngine(
            FilterRuleSnapshot(blocklistDomains = mapOf("doubleclick.net" to "Test List")),
            clockMs = { now }
        )

        assertTrue(engine.evaluate("doubleclick.net").isBlocked)
        assertTrue(engine.allowTemporarily("doubleclick.net", durationMs = 5_000L))
        assertFalse(engine.evaluate("doubleclick.net").isBlocked)

        now += 6_000L
        assertTrue(engine.evaluate("doubleclick.net").isBlocked)
    }
}
