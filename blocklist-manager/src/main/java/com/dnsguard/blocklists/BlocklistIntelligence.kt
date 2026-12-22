package com.dnsguard.blocklists

import com.dnsguard.core.DomainNormalizer

data class BlocklistAuditReport(
    val totalLines: Int,
    val validUniqueDomains: List<String>,
    val duplicateCount: Int,
    val malformedCount: Int,
    val commentOrBlankCount: Int
)

/**
 * Inspects raw hosts/domain lists for quality, duplicates, and malformed entries.
 */
object BlocklistIntelligence {
    private val IGNORED_HOSTS = setOf(
        "localhost", "localhost.localdomain", "local", "broadcasthost",
        "ip6-localhost", "ip6-loopback", "ip6-localnet", "ip6-mcastprefix",
        "ip6-allnodes", "ip6-allrouters", "ip6-allhosts"
    )

    fun analyze(content: String, maxEntries: Int = 300_000): BlocklistAuditReport {
        val seen = LinkedHashSet<String>()
        var total = 0
        var duplicates = 0
        var malformed = 0
        var skipped = 0

        content.lineSequence().forEach { rawLine ->
            total++
            if (seen.size >= maxEntries) return@forEach
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty() || line.startsWith("!")) {
                skipped++
                return@forEach
            }

            val candidate = when {
                line.startsWith("||") && line.endsWith("^") -> line.removePrefix("||").removeSuffix("^")
                line.startsWith("0.0.0.0 ") || line.startsWith("127.0.0.1 ") ||
                    line.startsWith("::1 ") || line.startsWith(":: ") ->
                    line.split(Regex("\\s+")).getOrNull(1).orEmpty()
                !line.contains(' ') && !line.contains('	') -> line
                else -> ""
            }

            if (candidate.isEmpty() || candidate in IGNORED_HOSTS) {
                skipped++
                return@forEach
            }

            val normalized = DomainNormalizer.normalize(candidate)
            if (normalized == null) {
                malformed++
            } else if (!seen.add(normalized)) {
                duplicates++
            }
        }

        return BlocklistAuditReport(
            totalLines = total,
            validUniqueDomains = seen.toList(),
            duplicateCount = duplicates,
            malformedCount = malformed,
            commentOrBlankCount = skipped
        )
    }
}
