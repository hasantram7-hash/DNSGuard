package com.dnsguard.feature.blocklists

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
import com.dnsguard.core.BlocklistSource
import com.dnsguard.core.DomainRule
import com.dnsguard.core.RuleType

@Composable
fun BlocklistsScreen(
    blocklists: List<BlocklistSource>,
    rules: List<DomainRule>,
    isRefreshing: Boolean,
    onToggleBlocklist: (String, Boolean) -> Unit,
    onRefreshAll: () -> Unit,
    onAddBlocklist: (String, String) -> Unit,
    onRemoveBlocklist: (String) -> Unit,
    onAddRule: (String, RuleType, String) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var newDomain by remember { mutableStateOf("") }
    var newRuleType by remember { mutableStateOf(RuleType.WHITELIST) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Lists & Rules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onRefreshAll, enabled = !isRefreshing) {
                Text(if (isRefreshing) "Updating…" else "Refresh")
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Blocklists") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Exceptions") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(blocklists, key = { it.id }) { list ->
                    Surface(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(list.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Switch(checked = list.enabled, onCheckedChange = { onToggleBlocklist(list.id, it) })
                            }
                            Text(list.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${list.domainCount} domains · License: ${list.license}", style = MaterialTheme.typography.labelSmall)
                            list.lastError?.let {
                                Text("Error: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!list.isBuiltIn) {
                                TextButton(onClick = { onRemoveBlocklist(list.id) }) { Text("Remove list") }
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Whitelist entries always take precedence over blacklist and blocklist rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newDomain,
                        onValueChange = { newDomain = it },
                        label = { Text("Domain (e.g. example.com)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newDomain.isNotBlank()) {
                                onAddRule(newDomain.trim(), newRuleType, "User rule")
                                newDomain = ""
                            }
                        },
                        shape = MaterialTheme.shapes.small
                    ) { Text("Add") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = newRuleType == RuleType.WHITELIST,
                        onClick = { newRuleType = RuleType.WHITELIST },
                        label = { Text("Whitelist") }
                    )
                    FilterChip(
                        selected = newRuleType == RuleType.BLACKLIST,
                        onClick = { newRuleType = RuleType.BLACKLIST },
                        label = { Text("Blacklist") }
                    )
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search rules") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val filtered = rules.filter { search.isBlank() || it.domain.contains(search, ignoreCase = true) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { rule ->
                        Surface(
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.domain, fontWeight = FontWeight.Medium)
                                    Text(rule.type.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onDeleteRule(rule.id) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}
