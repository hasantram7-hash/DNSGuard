package com.dnsguard.core

/**
 * Computes an explainable 0..100 network health score strictly from real measurements.
 * Never fabricates scores or claims absolute cybersecurity protection.
 */
object NetworkHealthScoreEngine {
    fun evaluate(
        isNetworkConnected: Boolean,
        isProtectionActive: Boolean,
        isEncryptedDoh: Boolean,
        providerReachable: Boolean?,
        lastLatencyMs: Long?,
        activeBlocklistCount: Int,
        oldestListUpdatedMs: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): NetworkHealthReport {
        val factors = mutableListOf<HealthFactor>()
        val issues = mutableListOf<String>()
        val recs = mutableListOf<String>()

        // 1. Connectivity (20)
        val connScore = if (isNetworkConnected) 20 else 0
        factors += HealthFactor("Network connectivity", connScore, 20, if (isNetworkConnected) "OK" else "Offline",
            if (isNetworkConnected) "Active internet transport detected." else "No active internet transport.")
        if (!isNetworkConnected) {
            issues += "Device appears offline."
            recs += "Check Wi-Fi or mobile data connectivity."
        }

        // 2. Filtering engine (25)
        val engScore = if (isProtectionActive) 25 else 0
        factors += HealthFactor("Filtering engine", engScore, 25, if (isProtectionActive) "Active" else "Stopped",
            if (isProtectionActive) "Local VpnService DNS filter is running." else "DNS Guard protection is paused or stopped.")
        if (!isProtectionActive) {
            issues += "DNS protection is not active."
            recs += "Tap the shield on Home to start local DNS filtering."
        }

        // 3. Encrypted DNS (20)
        val encScore = if (isEncryptedDoh) 20 else 5
        factors += HealthFactor("Encrypted DNS", encScore, 20, if (isEncryptedDoh) "DoH" else "Reference",
            if (isEncryptedDoh) "Upstream queries use encrypted HTTPS (RFC 8484)." else "Selected provider is not configured for DoH forwarding.")
        if (!isEncryptedDoh) {
            issues += "Encrypted DoH forwarding is not selected."
            recs += "Choose a DoH provider in Settings."
        }

        // 4. Provider availability & latency (20)
        val latScore = when {
            providerReachable == false -> 0
            lastLatencyMs == null -> 10
            lastLatencyMs <= 40 -> 20
            lastLatencyMs <= 100 -> 15
            lastLatencyMs <= 250 -> 10
            else -> 5
        }
        val latStatus = when {
            providerReachable == false -> "Unreachable"
            lastLatencyMs == null -> "Unmeasured"
            else -> "${lastLatencyMs} ms"
        }
        factors += HealthFactor("Resolver latency", latScore, 20, latStatus,
            "Based on the most recent measured upstream DNS response.")
        if (providerReachable == false) {
            issues += "Active DNS provider failed its last check."
            recs += "Switch DNS provider or run DNS Benchmark in Tools."
        }

        // 5. Blocklist freshness (15)
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
        val listScore = when {
            activeBlocklistCount == 0 -> 0
            oldestListUpdatedMs == null || oldestListUpdatedMs <= 0L -> 8
            (nowMs - oldestListUpdatedMs) <= sevenDaysMs -> 15
            else -> 7
        }
        factors += HealthFactor("Blocklist freshness", listScore, 15,
            if (activeBlocklistCount == 0) "None" else "$activeBlocklistCount active",
            if (activeBlocklistCount == 0) "No filtering lists enabled." else "Checks whether enabled lists were refreshed within 7 days.")
        if (activeBlocklistCount == 0) {
            issues += "No blocklists are enabled."
            recs += "Enable at least one verified blocklist in Protection."
        } else if (oldestListUpdatedMs != null && oldestListUpdatedMs > 0L && (nowMs - oldestListUpdatedMs) > sevenDaysMs) {
            issues += "One or more blocklists are over 7 days old."
            recs += "Refresh blocklists in the Blocklist Health Center."
        }

        val total = factors.sumOf { it.score }.coerceIn(0, 100)
        return NetworkHealthReport(total, factors, issues, recs)
    }
}
