package com.dnsguard.feature.providers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dnsguard.core.DnsProtocol
import com.dnsguard.core.DnsProvider

@Composable
fun ProvidersScreen(
    providers: List<DnsProvider>,
    activeProviderId: String,
    testResults: Map<String, String>,
    onSelect: (String) -> Unit,
    onTest: (DnsProvider) -> Unit,
    onAddCustom: (name: String, protocol: DnsProtocol, endpoint: String, supportsFiltering: Boolean) -> Unit,
    onRemoveCustom: (String) -> Unit,
    onBack: () -> Unit
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("DNS Providers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { showCustomDialog = true }) { Text("Add") }
        }
        HorizontalDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(providers, key = { it.id }) { provider ->
                val isSelected = provider.id == activeProviderId
                Surface(
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${provider.protocol.label} · ${if (provider.supportsFiltering) "Includes filtering" else "Unfiltered DNS"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(selected = isSelected, onClick = { onSelect(provider.id) })
                        }
                        Text(provider.endpoint, style = MaterialTheme.typography.bodySmall)
                        Text(provider.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        testResults[provider.id]?.let { result ->
                            Text("Test: $result", style = MaterialTheme.typography.labelMedium)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onTest(provider) }, shape = MaterialTheme.shapes.small) {
                                Text("Test")
                            }
                            if (provider.isCustom) {
                                TextButton(onClick = { onRemoveCustom(provider.id) }) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomDnsDialog(
            onDismiss = { showCustomDialog = false },
            onSave = { name, proto, endpoint, filtering ->
                onAddCustom(name, proto, endpoint, filtering)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun CustomDnsDialog(
    onDismiss: () -> Unit,
    onSave: (String, DnsProtocol, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(DnsProtocol.DOH) }
    var supportsFiltering by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom DNS Provider") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text(if (protocol == DnsProtocol.DOH) "HTTPS DoH URL" else "DoT Hostname") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = protocol == DnsProtocol.DOH,
                        onClick = { protocol = DnsProtocol.DOH },
                        label = { Text("DoH") }
                    )
                    FilterChip(
                        selected = protocol == DnsProtocol.DOT,
                        onClick = { protocol = DnsProtocol.DOT },
                        label = { Text("DoT") }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = supportsFiltering, onCheckedChange = { supportsFiltering = it })
                    Text("Provider performs server-side filtering", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), protocol, endpoint.trim(), supportsFiltering) },
                enabled = name.isNotBlank() && endpoint.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
