package com.dnsguard.core

/**
 * Generates local-only diagnostic reports with automatic redaction by default.
 * Never transmits reports automatically.
 */
object DiagnosticReportBuilder {
    fun build(
        appVersion: String,
        androidSdk: Int,
        protectionState: ProtectionState,
        activeProvider: DnsProvider,
        activeBlocklistNames: List<String>,
        recentError: String?,
        redactSensitive: Boolean = true
    ): String {
        val providerEndpoint = if (redactSensitive && activeProvider.isCustom) {
            "[REDACTED custom endpoint]"
        } else {
            activeProvider.endpoint
        }

        val safeError = if (recentError.isNullOrBlank()) {
            "None"
        } else if (redactSensitive) {
            recentError
                .replace(Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b"""), "[REDACTED_IP]")
                .replace(Regex("""https://\S+"""), "[REDACTED_URL]")
        } else {
            recentError
        }

        return buildString {
            appendLine("=== DNS Guard Local Diagnostic Report ===")
            appendLine("Redaction: ${if (redactSensitive) "ENABLED" else "OFF"}")
            appendLine("App version: $appVersion")
            appendLine("Android API level: $androidSdk")
            appendLine("Protection state: ${protectionState.name}")
            appendLine("DNS provider: ${activeProvider.name} (${activeProvider.protocol.label})")
            appendLine("Endpoint: $providerEndpoint")
            appendLine("Active blocklists (${activeBlocklistNames.size}): ${activeBlocklistNames.joinToString(", ").ifEmpty { "None" }}")
            appendLine("Last error: $safeError")
            appendLine("Note: DNS query history and browsing activity are excluded from diagnostic reports.")
        }
    }
}
