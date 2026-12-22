package com.dnsguard.dns

import java.util.LinkedHashMap

/**
 * Bounded TTL-aware LRU DNS cache to avoid unnecessary upstream round-trips.
 */
class DnsCache(
    private val maxEntries: Int = 1024,
    private val minTtlMs: Long = 30_000L,
    private val maxTtlMs: Long = 300_000L,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private data class Entry(
        val responseTemplate: ByteArray,
        val expiresAtMs: Long
    )

    private val map = object : LinkedHashMap<String, Entry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean {
            return size > maxEntries
        }
    }

    @Synchronized
    fun get(cacheKey: String, requestTxIdHi: Byte, requestTxIdLo: Byte): ByteArray? {
        val entry = map[cacheKey] ?: return null
        if (clockMs() >= entry.expiresAtMs) {
            map.remove(cacheKey)
            return null
        }
        val copy = entry.responseTemplate.copyOf()
        if (copy.size >= 2) {
            copy[0] = requestTxIdHi
            copy[1] = requestTxIdLo
        }
        return copy
    }

    @Synchronized
    fun put(cacheKey: String, responseBytes: ByteArray, ttlSeconds: Long = 60L) {
        if (responseBytes.size < 12) return
        val ttlMs = (ttlSeconds * 1000L).coerceIn(minTtlMs, maxTtlMs)
        map[cacheKey] = Entry(responseBytes.copyOf(), clockMs() + ttlMs)
    }

    @Synchronized
    fun clear() {
        map.clear()
    }

    @Synchronized
    fun size(): Int = map.size
}
