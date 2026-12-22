package com.dnsguard.blocklists

import com.dnsguard.core.DomainNormalizer

/**
 * Safely parses hosts files (0.0.0.0 / 127.0.0.1 domain), plain domain lists,
 * and basic AdBlock domain rules (||domain^), deduplicating and normalizing entries.
 */
object HostsParser {
    private val IGNORED_HOSTS = setOf(
        "localhost", "localhost.localdomain", "local", "broadcasthost",
        "ip6-localhost", "ip6-loopback", "ip6-localnet", "ip6-mcastprefix",
        "ip6-allnodes", "ip6-allrouters", "ip6-allhosts"
    )

    fun parse(content: String, maxEntries: Int = 300_000): List<String> {
        val result = LinkedHashSet<String>()
        content.lineSequence().forEach { rawLine ->
            if (result.size >= maxEntries) return@forEach
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty() || line.startsWith("!")) return@forEach

            val candidate = when {
                line.startsWith("||") && line.endsWith("^") -> {
                    line.removePrefix("||").removeSuffix("^")
                }
                line.startsWith("0.0.0.0 ") || line.startsWith("127.0.0.1 ") ||
                    line.startsWith("::1 ") || line.startsWith(":: ") -> {
                    line.split(Regex("\\s+")).getOrNull(1).orEmpty()
                }
                !line.contains(' ') && !line.contains('	') -> line
                else -> ""
            }

            if (candidate.isEmpty() || candidate in IGNORED_HOSTS) return@forEach
            DomainNormalizer.normalize(candidate)?.let { normalized ->
                result.add(normalized)
            }
        }
        return result.toList()
    }
}
