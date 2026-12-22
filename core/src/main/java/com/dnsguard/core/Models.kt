package com.dnsguard.core

import kotlinx.serialization.Serializable

enum class ProtectionState {
    DISCONNECTED,
    CONNECTING,
    PROTECTED,
    PERMISSION_REQUIRED,
    NETWORK_UNAVAILABLE,
    DNS_PROVIDER_UNAVAILABLE,
    ERROR
}

enum class DnsProtocol(val label: String) {
    DOH("DNS-over-HTTPS"),
    DOT("DNS-over-TLS")
}

@Serializable
data class DnsProvider(
    val id: String,
    val name: String,
    val protocol: DnsProtocol,
    val endpoint: String,
    val supportsFiltering: Boolean,
    val description: String,
    val isCustom: Boolean = false,
    val lastLatencyMs: Long? = null,
    val isReachable: Boolean? = null
)

@Serializable
data class BlocklistSource(
    val id: String,
    val name: String,
    val url: String,
    val description: String,
    val license: String,
    val attribution: String,
    val enabled: Boolean,
    val domainCount: Int = 0,
    val lastUpdatedEpochMs: Long? = null,
    val lastError: String? = null,
    val isBuiltIn: Boolean = true
)

enum class RuleType {
    WHITELIST,
    BLACKLIST
}

@Serializable
data class DomainRule(
    val id: Long = 0,
    val domain: String,
    val type: RuleType,
    val note: String = "",
    val source: String = "User rule",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

enum class FilterDecisionType {
    ALLOWED,
    ALLOWED_BY_WHITELIST,
    ALLOWED_TEMPORARILY,
    BLOCKED_BY_BLACKLIST,
    BLOCKED_BY_BLOCKLIST
}

data class FilterDecision(
    val normalizedDomain: String,
    val type: FilterDecisionType,
    val reason: String,
    val matchedRule: String? = null,
    val sourceName: String? = null
) {
    val isBlocked: Boolean
        get() = type == FilterDecisionType.BLOCKED_BY_BLACKLIST ||
            type == FilterDecisionType.BLOCKED_BY_BLOCKLIST
}

enum class BlockResponseMode {
    ZERO_IP,
    NXDOMAIN
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class DnsActivityRecord(
    val id: Long = 0,
    val domain: String,
    val queryType: String,
    val decision: FilterDecisionType,
    val reason: String,
    val sourceName: String?,
    val latencyMs: Long,
    val timestampEpochMs: Long
)

data class DashboardSnapshot(
    val protectionState: ProtectionState = ProtectionState.DISCONNECTED,
    val activeProvider: DnsProvider? = null,
    val isNetworkAvailable: Boolean = true,
    val networkLabel: String = "Unknown",
    val totalBlocked: Long = 0L,
    val totalAllowed: Long = 0L,
    val activeBlocklistCount: Int = 0,
    val totalBlockedDomainRules: Int = 0,
    val lastActivatedEpochMs: Long? = null,
    val averageLatencyMs: Long? = null,
    val lastErrorMessage: String? = null
)
