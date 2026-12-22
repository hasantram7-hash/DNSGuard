package com.dnsguard.dns

import com.dnsguard.core.DomainNormalizer
import com.dnsguard.core.FilterDecision
import com.dnsguard.core.FilterDecisionType
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

data class FilterRuleSnapshot(
    val whitelist: Map<String, String> = emptyMap(),   // domain -> source/note
    val blacklist: Map<String, String> = emptyMap(),   // domain -> source/note
    val blocklistDomains: Map<String, String> = emptyMap() // domain -> blocklist name
)

/**
 * Lock-free snapshot-based domain filtering engine.
 *
 * Precedence order (documented and deterministic):
 * 1. Temporary in-memory allowlist (with expiry)
 * 2. User Whitelist (exact match, then parent suffix match)
 * 3. User Blacklist (exact match, then parent suffix match)
 * 4. Enabled Blocklists (exact match, then parent suffix match)
 * 5. Default ALLOW
 *
 * Never blocks domains based on substring keyword heuristics.
 */
class DomainFilterEngine(
    initialSnapshot: FilterRuleSnapshot = FilterRuleSnapshot(),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val snapshotRef = AtomicReference(initialSnapshot)
    private val temporaryAllows = ConcurrentHashMap<String, Long>()

    fun updateSnapshot(
        whitelist: Map<String, String>,
        blacklist: Map<String, String>,
        blocklistDomains: Map<String, String>
    ) {
        val normWhite = buildNormalizedMap(whitelist)
        val normBlack = buildNormalizedMap(blacklist)
        val normBlock = buildNormalizedMap(blocklistDomains)
        snapshotRef.set(FilterRuleSnapshot(normWhite, normBlack, normBlock))
    }

    fun allowTemporarily(rawDomain: String, durationMs: Long = 10 * 60 * 1000L): Boolean {
        val normalized = DomainNormalizer.normalize(rawDomain) ?: return false
        temporaryAllows[normalized] = clockMs() + durationMs
        return true
    }

    fun clearTemporaryAllows() {
        temporaryAllows.clear()
    }

    fun activeRuleCount(): Int = snapshotRef.get().blocklistDomains.size

    fun evaluate(rawDomain: String): FilterDecision {
        val normalized = DomainNormalizer.normalize(rawDomain)
            ?: return FilterDecision(
                normalizedDomain = rawDomain.trim(),
                type = FilterDecisionType.ALLOWED,
                reason = "Invalid or local domain skipped"
            )

        val now = clockMs()
        val snap = snapshotRef.get()
        val candidates = DomainNormalizer.candidateSuffixes(normalized).toList()

        // 1. Temporary allowlist
        for (candidate in candidates) {
            val expiresAt = temporaryAllows[candidate]
            if (expiresAt != null) {
                if (now < expiresAt) {
                    return FilterDecision(
                        normalizedDomain = normalized,
                        type = FilterDecisionType.ALLOWED_TEMPORARILY,
                        reason = "Temporarily allowed by user",
                        matchedRule = candidate,
                        sourceName = "Temporary allow"
                    )
                } else {
                    temporaryAllows.remove(candidate)
                }
            }
        }

        // 2. User Whitelist
        for (candidate in candidates) {
            val source = snap.whitelist[candidate]
            if (source != null) {
                return FilterDecision(
                    normalizedDomain = normalized,
                    type = FilterDecisionType.ALLOWED_BY_WHITELIST,
                    reason = if (candidate == normalized) "Matched whitelist rule" else "Matched parent whitelist rule ($candidate)",
                    matchedRule = candidate,
                    sourceName = source
                )
            }
        }

        // 3. User Blacklist
        for (candidate in candidates) {
            val source = snap.blacklist[candidate]
            if (source != null) {
                return FilterDecision(
                    normalizedDomain = normalized,
                    type = FilterDecisionType.BLOCKED_BY_BLACKLIST,
                    reason = if (candidate == normalized) "Blocked by blacklist rule" else "Blocked by parent blacklist rule ($candidate)",
                    matchedRule = candidate,
                    sourceName = source
                )
            }
        }

        // 4. Enabled Blocklists
        for (candidate in candidates) {
            val source = snap.blocklistDomains[candidate]
            if (source != null) {
                return FilterDecision(
                    normalizedDomain = normalized,
                    type = FilterDecisionType.BLOCKED_BY_BLOCKLIST,
                    reason = if (candidate == normalized) "Listed in $source" else "Subdomain of $candidate in $source",
                    matchedRule = candidate,
                    sourceName = source
                )
            }
        }

        // 5. Default Allow
        return FilterDecision(
            normalizedDomain = normalized,
            type = FilterDecisionType.ALLOWED,
            reason = "No blocking rule matched"
        )
    }

    private fun buildNormalizedMap(input: Map<String, String>): Map<String, String> {
        val out = HashMap<String, String>(input.size)
        for ((k, v) in input) {
            val norm = DomainNormalizer.normalize(k) ?: continue
            out.putIfAbsent(norm, v)
        }
        return out
    }
}
