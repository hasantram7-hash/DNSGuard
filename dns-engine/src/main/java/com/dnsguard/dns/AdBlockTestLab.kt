package com.dnsguard.dns

import com.dnsguard.core.TestLabResult

/**
 * Harmless, controlled verification lab for DNS filtering rules.
 * Clearly marks simulated engine rule tests vs real network probes.
 */
object AdBlockTestLab {
    fun runRuleVerification(engine: DomainFilterEngine): List<TestLabResult> {
        val cases = listOf(
            Triple("Ad domain rule", "doubleclick.net", true),
            Triple("Subdomain ad rule", "sub.ads.example.com", true),
            Triple("Non-matching keyword safety", "advertising-news.org", false),
            Triple("Neutral reference domain", "wikipedia.org", false)
        )
        return cases.map { (name, domain, expectedBlocked) ->
            val decision = engine.evaluate(domain)
            TestLabResult(
                name = name,
                domain = domain,
                kind = "SIMULATED_RULE",
                expectedBlocked = expectedBlocked,
                actualBlocked = decision.isBlocked,
                reason = decision.reason,
                passed = decision.isBlocked == expectedBlocked
            )
        }
    }
}
