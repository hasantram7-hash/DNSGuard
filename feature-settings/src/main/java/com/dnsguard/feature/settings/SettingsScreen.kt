package com.dnsguard.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dnsguard.core.ThemeMode
import com.dnsguard.core.preferences.UserSettings

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onIpv6Change: (Boolean) -> Unit,
    onCacheChange: (Boolean) -> Unit,
    onAutoStartChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
    onResetAll: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(48.dp))
        }
        HorizontalDivider()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Appearance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            HorizontalDivider()
            Text("Networking", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ToggleRow("IPv6 DNS filtering", "Route fd00:1::2/128 in addition to IPv4.", settings.ipv6Enabled, onIpv6Change)
            ToggleRow("DNS cache", "Keep a bounded local LRU cache (30s–300s TTL).", settings.cacheEnabled, onCacheChange)
            ToggleRow("Auto-start on boot", "Restart protection after device reboot where Android permits.", settings.autoStartOnBoot, onAutoStartChange)

            HorizontalDivider()
            Text("Retention & Privacy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Local history retention: ${settings.historyRetentionDays} days", style = MaterialTheme.typography.bodyMedium)
            Text("Connection timeout: ${settings.connectionTimeoutSeconds} seconds", style = MaterialTheme.typography.bodyMedium)
            Text("Blocklist refresh interval: every ${settings.blocklistRefreshHours} hours", style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider()
            OutlinedButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small) {
                Text("About & Privacy Policy")
            }
            TextButton(onClick = onResetAll, modifier = Modifier.fillMaxWidth()) {
                Text("Reset all settings")
            }
        }
    }
}

@Composable
fun AboutPrivacyScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("About & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(48.dp))
        }
        HorizontalDivider()
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("DNS Guard v1.0.0", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("On-device DNS-level ad, tracker, and malware filter for Android.", style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider()
            Text("No backend. No Firebase. No analytics.", fontWeight = FontWeight.SemiBold)
            Text(
                "DNS queries are evaluated locally inside Android's VpnService using DNS-only /32 and /128 host routes. Allowed queries are forwarded over encrypted DNS-over-HTTPS directly to the provider you select.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "DNS-level filtering cannot block every first-party or in-stream ad delivered from the same domain as primary content. Encrypted DNS does not make all internet traffic anonymous.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
