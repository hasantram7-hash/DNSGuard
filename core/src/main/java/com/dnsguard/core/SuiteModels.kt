package com.dnsguard.core

import kotlinx.serialization.Serializable

enum class ThreatCategory(val label: String, val description: String) {
    ADVERTISING("Advertising", "Known ad-serving domains from verified blocklists."),
    ANALYTICS("Analytics", "Usage measurement and behavioral analytics endpoints."),
    SOCIAL_TRACKING("Social tracking", "Social widget and cross-app pixel trackers."),
    CROSS_SITE_TRACKING("Cross-site tracking", "Third-party identity and retargeting networks."),
    TELEMETRY("Telemetry", "Device and application diagnostic reporting hosts."),
    MALWARE("Malware", "Domains flagged for malware distribution by verified feeds."),
    PHISHING("Phishing", "Domains flagged for credential phishing by verified feeds."),
    UNKNOWN_TRACKER("Unknown tracker", "Uncategorized tracking domains reported by community lists."),
    CUSTOM("Custom", "User-authored local rule.")
}

@Serializable
data class ProtectionProfile(
    val id: String,
    val name: String,
    val description: String,
    val providerId: String,
    val enabledBlocklistIds: Set<String>,
    val enabledCategories: Set<ThreatCategory>,
    val cacheEnabled: Boolean = true,
    val ipv6Enabled: Boolean = true,
    val isBuiltIn: Boolean = true
)

@Serializable
data class EnhancedDomainRule(
    val id: Long = 0,
    val domain: String,
    val type: RuleType,
    val includeSubdomains: Boolean = true,
    val category: ThreatCategory = ThreatCategory.CUSTOM,
    val priority: Int = 100,
    val description: String = "",
    val source: String = "User rule",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

enum class TimelineEventType(val label: String) {
    PROTECTION_ENABLED("Protection enabled"),
    PROTECTION_DISABLED("Protection disabled"),
    PROVIDER_CHANGED("DNS provider changed"),
    BLOCKLIST_UPDATED("Blocklist updated"),
    NETWORK_CHANGED("Network changed"),
    CONNECTION_FAILURE("Connection failure"),
    PROTECTION_RESTORED("Protection restored"),
    PROFILE_SWITCHED("Profile switched")
}

data class TimelineEvent(
    val id: Long = 0,
    val type: TimelineEventType,
    val summary: String,
    val detail: String = "",
    val timestampEpochMs: Long = System.currentTimeMillis()
)

enum class DnsRecordType(val code: Int, val label: String) {
    A(1, "A"),
    AAAA(28, "AAAA"),
    MX(15, "MX"),
    TXT(16, "TXT"),
    CNAME(5, "CNAME"),
    NS(2, "NS"),
    SOA(6, "SOA")
}

data class DnsPlaygroundResult(
    val domain: String,
    val recordType: DnsRecordType,
    val resolverName: String,
    val answers: List<String>,
    val latencyMs: Long,
    val filterDecision: FilterDecision?,
    val error: String? = null
)

data class RdapInfo(
    val domain: String,
    val registrar: String?,
    val status: List<String>,
    val nameservers: List<String>,
    val registeredDate: String?,
    val expirationDate: String?,
    val source: String = "rdap.org (public RDAP)",
    val note: String? = null,
    val error: String? = null
)

data class HealthFactor(
    val label: String,
    val score: Int,
    val maxScore: Int,
    val status: String,
    val detail: String
)

data class NetworkHealthReport(
    val overallScore: Int,
    val factors: List<HealthFactor>,
    val issues: List<String>,
    val recommendations: List<String>,
    val disclaimer: String = "Reflects local DNS configuration and measured connectivity only—not a guarantee of complete device security."
)

data class PrivacyAuditCheck(
    val id: String,
    val title: String,
    val status: String, // PASS, WARN, INFO
    val isLocalCheckOnly: Boolean,
    val explanation: String
)

data class TestLabResult(
    val name: String,
    val domain: String,
    val kind: String, // SIMULATED_RULE or LIVE_NETWORK
    val expectedBlocked: Boolean,
    val actualBlocked: Boolean,
    val reason: String,
    val passed: Boolean
)

@Serializable
data class QrConfigPayload(
    val version: Int = 1,
    val profileName: String,
    val providerId: String,
    val enabledBlocklistIds: List<String>,
    val whitelist: List<String>,
    val blacklist: List<String>,
    val enabledCategories: List<String> = emptyList()
)

object BuiltInProfiles {
    val all: List<ProtectionProfile> = listOf(
        ProtectionProfile(
            id = "balanced",
            name = "Balanced",
            description = "Blocks common ads, malware, and phishing while minimizing breakage.",
            providerId = "cloudflare-standard",
            enabledBlocklistIds = setOf("stevenblack-base", "pgl-yoyo"),
            enabledCategories = setOf(
                ThreatCategory.ADVERTISING,
                ThreatCategory.MALWARE,
                ThreatCategory.PHISHING
            )
        ),
        ProtectionProfile(
            id = "strict",
            name = "Strict",
            description = "Enables all ad, tracker, telemetry, malware, and phishing categories.",
            providerId = "adguard-default",
            enabledBlocklistIds = setOf("stevenblack-base", "pgl-yoyo", "adaway-default"),
            enabledCategories = ThreatCategory.entries.toSet()
        ),
        ProtectionProfile(
            id = "privacy",
            name = "Privacy-Focused",
            description = "Emphasizes anti-tracking, cross-site blocking, and Quad9 threat protection.",
            providerId = "quad9-security",
            enabledBlocklistIds = setOf("stevenblack-base", "pgl-yoyo"),
            enabledCategories = setOf(
                ThreatCategory.ANALYTICS,
                ThreatCategory.SOCIAL_TRACKING,
                ThreatCategory.CROSS_SITE_TRACKING,
                ThreatCategory.TELEMETRY,
                ThreatCategory.MALWARE,
                ThreatCategory.PHISHING
            )
        ),
        ProtectionProfile(
            id = "family",
            name = "Family",
            description = "Combines ad/malware blocking with optional adult-domain filtering.",
            providerId = "adguard-default",
            enabledBlocklistIds = setOf("stevenblack-base", "pgl-yoyo"),
            enabledCategories = setOf(
                ThreatCategory.ADVERTISING,
                ThreatCategory.MALWARE,
                ThreatCategory.PHISHING,
                ThreatCategory.CROSS_SITE_TRACKING
            )
        )
    )
}
