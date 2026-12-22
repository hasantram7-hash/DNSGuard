package com.dnsguard.dns

import com.dnsguard.core.DiagnosticReportBuilder
import com.dnsguard.core.DnsProtocol
import com.dnsguard.core.DnsProvider
import com.dnsguard.core.NetworkHealthScoreEngine
import com.dnsguard.core.ProtectionState
import com.dnsguard.core.QrConfigCodec
import com.dnsguard.core.QrConfigPayload
import com.dnsguard.core.QrImportValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuiteUnitTests {

    @Test
    fun qrCodecAcceptsValidAndRejectsMalformedOrSecrets() {
        val payload = QrConfigPayload(
            profileName = "Balanced",
            providerId = "cloudflare-standard",
            enabledBlocklistIds = listOf("stevenblack-base"),
            whitelist = listOf("example.com", "example.com"),
            blacklist = listOf("ads.example.test")
        )
        val encoded = QrConfigCodec.encode(payload)
        val valid = QrConfigCodec.validateAndDecode(encoded)
        assertTrue(valid is QrImportValidation.Valid)

        val rejected = QrConfigCodec.validateAndDecode("{\"password\":\"1234\"}")
        assertTrue(rejected is QrImportValidation.Invalid)

        val scriptRejected = QrConfigCodec.validateAndDecode("<script>alert(1)</script>")
        assertTrue(scriptRejected is QrImportValidation.Invalid)
    }

    @Test
    fun diagnosticReportRedactsIpsAndCustomUrls() {
        val provider = DnsProvider(
            id = "custom-1",
            name = "My DoH",
            protocol = DnsProtocol.DOH,
            endpoint = "https://secret.example.org/dns-query",
            supportsFiltering = false,
            description = "Custom",
            isCustom = true
        )
        val report = DiagnosticReportBuilder.build(
            appVersion = "1.0.0",
            androidSdk = 36,
            protectionState = ProtectionState.PROTECTED,
            activeProvider = provider,
            activeBlocklistNames = listOf("StevenBlack"),
            recentError = "Timeout reaching 192.168.1.5 at https://secret.example.org/dns-query",
            redactSensitive = true
        )
        assertFalse(report.contains("192.168.1.5"))
        assertFalse(report.contains("https://secret.example.org/dns-query"))
        assertTrue(report.contains("[REDACTED_IP]"))
        assertTrue(report.contains("[REDACTED custom endpoint]"))
    }

    @Test
    fun healthScoreReflectsRealStateAndNeverFabricates() {
        val offline = NetworkHealthScoreEngine.evaluate(
            isNetworkConnected = false,
            isProtectionActive = false,
            isEncryptedDoh = true,
            providerReachable = false,
            lastLatencyMs = null,
            activeBlocklistCount = 0,
            oldestListUpdatedMs = null
        )
        assertTrue(offline.overallScore < 40)
        assertTrue(offline.issues.isNotEmpty())

        val healthy = NetworkHealthScoreEngine.evaluate(
            isNetworkConnected = true,
            isProtectionActive = true,
            isEncryptedDoh = true,
            providerReachable = true,
            lastLatencyMs = 18L,
            activeBlocklistCount = 2,
            oldestListUpdatedMs = System.currentTimeMillis()
        )
        assertEquals(100, healthy.overallScore)
        assertTrue(healthy.issues.isEmpty())
    }

    @Test
    fun adBlockTestLabVerifiesRulePrecedenceAndKeywordSafety() {
        val engine = DomainFilterEngine(
            FilterRuleSnapshot(
                blocklistDomains = mapOf(
                    "doubleclick.net" to "StevenBlack",
                    "ads.example.com" to "StevenBlack"
                )
            )
        )
        val results = AdBlockTestLab.runRuleVerification(engine)
        assertTrue(results.all { it.passed })
    }
}
