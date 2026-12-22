package com.dnsguard.core

import java.net.IDN
import java.util.Locale

object DomainNormalizer {
    private val LABEL_REGEX = Regex("^[a-z0-9](?:[a-z0-9-_]{0,61}[a-z0-9])?$")

    /**
     * Normalizes a domain to lowercase ASCII punycode without leading/trailing dots or whitespace.
     * Returns null when the input is not a syntactically valid domain name.
     */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .trim('.')
            .lowercase(Locale.ROOT)

        if (trimmed.isEmpty() || trimmed.length > 253) return null
        if (trimmed == "localhost") return null

        val ascii = try {
            IDN.toASCII(trimmed, IDN.ALLOW_UNASSIGNED).lowercase(Locale.ROOT)
        } catch (_: IllegalArgumentException) {
            return null
        }

        if (ascii.length > 253 || !ascii.contains('.')) return null
        val labels = ascii.split('.')
        if (labels.any { it.isEmpty() || it.length > 63 || !LABEL_REGEX.matches(it) }) {
            return null
        }
        return ascii
    }

    /**
     * Generates parent domain candidates from most-specific to second-level.
     * Example: "a.b.example.com" -> ["a.b.example.com", "b.example.com", "example.com"]
     */
    fun candidateSuffixes(normalizedDomain: String): Sequence<String> = sequence {
        var current = normalizedDomain
        while (current.contains('.')) {
            yield(current)
            val nextDot = current.indexOf('.')
            if (nextDot == -1 || nextDot + 1 >= current.length) break
            current = current.substring(nextDot + 1)
        }
    }
}
