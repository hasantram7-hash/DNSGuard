package com.dnsguard.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dnsguard.core.BlockResponseMode
import com.dnsguard.core.DnsProvider
import com.dnsguard.core.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "dnsguard_settings")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val vpnConsentAccepted: Boolean = false,
    val activeProviderId: String = "cloudflare-standard",
    val customProviders: List<DnsProvider> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.LIGHT, // White Premium default
    val autoStartOnBoot: Boolean = false,
    val ipv6Enabled: Boolean = true,
    val cacheEnabled: Boolean = true,
    val smartFirewallEnabled: Boolean = true,
    val antiTrackingEnabled: Boolean = true,
    val familyProtectionEnabled: Boolean = false,
    val pauseUntilEpochMs: Long = 0L,
    val connectionTimeoutSeconds: Int = 5,
    val blocklistRefreshHours: Int = 24,
    val historyRetentionDays: Int = 7,
    val blockResponseMode: BlockResponseMode = BlockResponseMode.ZERO_IP,
    val excludedPackages: Set<String> = emptySet(),
    val lastActivatedEpochMs: Long = 0L
)

class SettingsRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val vpnConsent = booleanPreferencesKey("vpn_consent_accepted")
        val activeProviderId = stringPreferencesKey("active_provider_id")
        val customProvidersJson = stringPreferencesKey("custom_providers_json")
        val themeMode = stringPreferencesKey("theme_mode")
        val autoStart = booleanPreferencesKey("auto_start_boot")
        val ipv6Enabled = booleanPreferencesKey("ipv6_enabled")
        val cacheEnabled = booleanPreferencesKey("cache_enabled")
        val smartFirewall = booleanPreferencesKey("smart_firewall_enabled")
        val antiTracking = booleanPreferencesKey("anti_tracking_enabled")
        val familyProtection = booleanPreferencesKey("family_protection_enabled")
        val pauseUntil = longPreferencesKey("pause_until_ms")
        val timeoutSeconds = intPreferencesKey("timeout_seconds")
        val refreshHours = intPreferencesKey("refresh_hours")
        val retentionDays = intPreferencesKey("retention_days")
        val blockMode = stringPreferencesKey("block_response_mode")
        val excludedPackages = stringSetPreferencesKey("excluded_packages")
        val lastActivated = longPreferencesKey("last_activated_ms")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val customList = prefs[Keys.customProvidersJson]?.let { raw ->
            runCatching { json.decodeFromString<List<DnsProvider>>(raw) }.getOrDefault(emptyList())
        } ?: emptyList()

        UserSettings(
            onboardingCompleted = prefs[Keys.onboardingDone] ?: false,
            vpnConsentAccepted = prefs[Keys.vpnConsent] ?: false,
            activeProviderId = prefs[Keys.activeProviderId] ?: "cloudflare-standard",
            customProviders = customList,
            themeMode = prefs[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIGHT,
            autoStartOnBoot = prefs[Keys.autoStart] ?: false,
            ipv6Enabled = prefs[Keys.ipv6Enabled] ?: true,
            cacheEnabled = prefs[Keys.cacheEnabled] ?: true,
            smartFirewallEnabled = prefs[Keys.smartFirewall] ?: true,
            antiTrackingEnabled = prefs[Keys.antiTracking] ?: true,
            familyProtectionEnabled = prefs[Keys.familyProtection] ?: false,
            pauseUntilEpochMs = prefs[Keys.pauseUntil] ?: 0L,
            connectionTimeoutSeconds = prefs[Keys.timeoutSeconds] ?: 5,
            blocklistRefreshHours = prefs[Keys.refreshHours] ?: 24,
            historyRetentionDays = prefs[Keys.retentionDays] ?: 7,
            blockResponseMode = prefs[Keys.blockMode]
                ?.let { runCatching { BlockResponseMode.valueOf(it) }.getOrNull() }
                ?: BlockResponseMode.ZERO_IP,
            excludedPackages = prefs[Keys.excludedPackages] ?: emptySet(),
            lastActivatedEpochMs = prefs[Keys.lastActivated] ?: 0L
        )
    }

    suspend fun completeOnboarding() { context.dataStore.edit { it[Keys.onboardingDone] = true } }
    suspend fun setVpnConsent(accepted: Boolean) { context.dataStore.edit { it[Keys.vpnConsent] = accepted } }
    suspend fun setActiveProvider(id: String) { context.dataStore.edit { it[Keys.activeProviderId] = id } }
    suspend fun saveCustomProviders(providers: List<DnsProvider>) {
        context.dataStore.edit { it[Keys.customProvidersJson] = json.encodeToString(providers) }
    }
    suspend fun setThemeMode(mode: ThemeMode) { context.dataStore.edit { it[Keys.themeMode] = mode.name } }
    suspend fun setAutoStartOnBoot(enabled: Boolean) { context.dataStore.edit { it[Keys.autoStart] = enabled } }
    suspend fun setIpv6Enabled(enabled: Boolean) { context.dataStore.edit { it[Keys.ipv6Enabled] = enabled } }
    suspend fun setCacheEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.cacheEnabled] = enabled } }
    suspend fun setSmartFirewall(enabled: Boolean) { context.dataStore.edit { it[Keys.smartFirewall] = enabled } }
    suspend fun setAntiTracking(enabled: Boolean) { context.dataStore.edit { it[Keys.antiTracking] = enabled } }
    suspend fun setFamilyProtection(enabled: Boolean) { context.dataStore.edit { it[Keys.familyProtection] = enabled } }
    suspend fun setPauseUntil(epochMs: Long) { context.dataStore.edit { it[Keys.pauseUntil] = epochMs } }
    suspend fun setTimeoutSeconds(seconds: Int) { context.dataStore.edit { it[Keys.timeoutSeconds] = seconds.coerceIn(2, 20) } }
    suspend fun setRefreshHours(hours: Int) { context.dataStore.edit { it[Keys.refreshHours] = hours.coerceIn(6, 168) } }
    suspend fun setRetentionDays(days: Int) { context.dataStore.edit { it[Keys.retentionDays] = days.coerceIn(1, 90) } }
    suspend fun toggleExcludedPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.excludedPackages]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.excludedPackages] = current
        }
    }
    suspend fun recordActivation(timestampMs: Long) { context.dataStore.edit { it[Keys.lastActivated] = timestampMs } }
    suspend fun resetAll() { context.dataStore.edit { it.clear() } }
}
