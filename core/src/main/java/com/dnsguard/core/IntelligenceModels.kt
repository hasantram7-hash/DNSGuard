package com.dnsguard.core

data class BenchmarkResult(
    val providerId: String,
    val providerName: String,
    val protocol: DnsProtocol,
    val avgLatencyMs: Long?,
    val minLatencyMs: Long?,
    val successRatePercent: Int,
    val error: String? = null
)

data class NetworkDiagnosticsSnapshot(
    val isConnected: Boolean,
    val transportLabel: String,
    val hasIpv4: Boolean,
    val hasIpv6: Boolean,
    val isPrivateDnsActive: Boolean,
    val privateDnsMode: String,
    val hasExternalVpnConflict: Boolean,
    val advisory: String?
)

enum class RecommendationSeverity { INFO, WARNING }

data class SmartRecommendation(
    val id: String,
    val title: String,
    val detail: String,
    val severity: RecommendationSeverity
)

/**
 * Generates strictly factual, configuration-driven recommendations.
 * Never fabricates threats or warnings.
 */
object SmartRecommendationsEngine {
    fun evaluate(
        activeBlocklistCount: Int,
        lastProviderError: String?,
        whitelistCount: Int,
        oldestListUpdatedMs: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): List<SmartRecommendation> {
        val items = mutableListOf<SmartRecommendation>()
        if (activeBlocklistCount == 0) {
            items.add(
                SmartRecommendation(
                    id = "no-lists",
                    title = "No filtering lists enabled",
                    detail = "Enable at least one blocklist in Protection to block known ad and tracking domains.",
                    severity = RecommendationSeverity.WARNING
                )
            )
        }
        if (!lastProviderError.isNullOrBlank()) {
            items.add(
                SmartRecommendation(
                    id = "provider-error",
                    title = "DNS provider connection issue",
                    detail = "Last upstream error: $lastProviderError. Run DNS Benchmark in Tools to check alternatives.",
                    severity = RecommendationSeverity.WARNING
                )
            )
        }
        if (whitelistCount > 0) {
            items.add(
                SmartRecommendation(
                    id = "whitelist-active",
                    title = "$whitelistCount custom whitelist exception${if (whitelistCount == 1) "" else "s"} active",
                    detail = "Whitelisted domains always override blacklist and blocklist rules.",
                    severity = RecommendationSeverity.INFO
                )
            )
        }
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
        if (oldestListUpdatedMs != null && oldestListUpdatedMs > 0L && (nowMs - oldestListUpdatedMs) > sevenDaysMs) {
            items.add(
                SmartRecommendation(
                    id = "stale-list",
                    title = "Blocklist refresh recommended",
                    detail = "One or more enabled lists have not been updated in over 7 days.",
                    severity = RecommendationSeverity.INFO
                )
            )
        }
        return items
    }
}
