package com.dnsguard.feature.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dnsguard.core.FilterDecisionType
import com.dnsguard.statistics.ActivitySummary
import com.dnsguard.statistics.ActivityWindow

@Composable
fun ActivityScreen(
    window: ActivityWindow,
    summary: ActivitySummary,
    onSelectWindow: (ActivityWindow) -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onClearHistory) { Text("Clear") }
        }
        HorizontalDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActivityWindow.entries.forEach { w ->
                        FilterChip(
                            selected = w == window,
                            onClick = { onSelectWindow(w) },
                            label = { Text(w.label) }
                        )
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Total", summary.totalCount.toString(), Modifier.weight(1f))
                    StatBox("Blocked", summary.blockedCount.toString(), Modifier.weight(1f))
                    StatBox("Rate", "${summary.blockRatePercent}%", Modifier.weight(1f))
                }
            }

            if (summary.topBlocked.isNotEmpty()) {
                item { Text("Top blocked domains", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                items(summary.topBlocked) { row ->
                    Surface(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(row.domain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(row.hitCount.toString(), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item { Text("Recent queries (local only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }

            if (summary.recentEvents.isEmpty()) {
                item {
                    Text(
                        "No DNS events recorded in this period.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(summary.recentEvents, key = { it.id }) { event ->
                    val blocked = event.decision == FilterDecisionType.BLOCKED_BY_BLACKLIST ||
                        event.decision == FilterDecisionType.BLOCKED_BY_BLOCKLIST
                    Surface(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(event.domain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text(
                                    if (blocked) "BLOCKED" else "ALLOWED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                "${event.queryType} · ${event.reason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
