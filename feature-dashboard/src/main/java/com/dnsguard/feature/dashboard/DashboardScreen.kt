package com.dnsguard.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnsguard.core.DashboardSnapshot
import com.dnsguard.core.ProtectionState

private val MidnightTop = Color(0xFF070B19)
private val SapphireBottom = Color(0xFF0E1A36)
private val GlassFill = Color(0xA616223C)   // 65% opacity
private val GlassBorder = Color(0x29FFFFFF) // rgba(255,255,255,0.16)
private val Cyan = Color(0xFF00D4FF)
private val Coral = Color(0xFFFF453A)

enum class GameModePreset(val title: String, val subtitle: String, val tag: String) {
    OPEN_WORLD("Open World Turbo", "Balanced DNS cache & steady routing", "BALANCED"),
    COMPETITIVE_FPS("Competitive FPS", "Lowest lookup overhead & fast ping", "LOW PING"),
    CLOUD_GAMING("Cloud Gaming", "Stream-stable DoH & zero packet drops", "STREAM")
}

@Composable
fun DashboardScreen(
    snapshot: DashboardSnapshot,
    onToggleProtection: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenBlocklists: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var activeGameMode by remember { mutableStateOf(GameModePreset.COMPETITIVE_FPS) }
    val isProtected = snapshot.protectionState == ProtectionState.PROTECTED
    val totalQueries = snapshot.totalBlocked + snapshot.totalAllowed
    val pingText = snapshot.averageLatencyMs?.let { "$it ms" } ?: "—"

    val islandText = when (snapshot.protectionState) {
        ProtectionState.PROTECTED -> "${pingText}  •  ULTRA LINK"
        ProtectionState.CONNECTING -> "SYNCING  •  CONNECTING"
        ProtectionState.NETWORK_UNAVAILABLE -> "OFFLINE  •  NO NETWORK"
        ProtectionState.DNS_PROVIDER_UNAVAILABLE -> "RETRY  •  DNS TIMEOUT"
        ProtectionState.PERMISSION_REQUIRED -> "ACTION  •  VPN CONSENT"
        ProtectionState.ERROR -> "ALERT  •  CHECK ENGINE"
        ProtectionState.DISCONNECTED -> "STANDBY  •  TAP SHIELD"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightTop, SapphireBottom)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Dynamic Island-style live status pill
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = GlassFill,
                    border = BorderStroke(0.8.dp, GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isProtected) Cyan else Color(0xFF7D8AA8))
                        )
                        Text(
                            islandText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // Bold iOS Large Title + ARCADE PRO badge + circular Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "DNS Guard",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0x2600D4FF),
                            border = BorderStroke(0.8.dp, Color(0x6600D4FF))
                        ) {
                            Text(
                                "ARCADE PRO",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = Cyan
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = GlassFill,
                    border = BorderStroke(0.8.dp, GlassBorder),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Spatial Hero Card with layered crystal shield over sapphire light waves
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = GlassFill,
                border = BorderStroke(0.8.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth().height(238.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val wave1 = Path().apply {
                            moveTo(0f, h * 0.68f)
                            cubicTo(w * 0.25f, h * 0.50f, w * 0.55f, h * 0.85f, w, h * 0.58f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            path = wave1,
                            brush = Brush.horizontalGradient(
                                listOf(Color(0x3300D4FF), Color(0x222563EB), Color(0x1100D4FF))
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    if (isProtected) Color(0x4000D4FF) else Color(0x1F8AA4D6),
                                    Color.Transparent
                                ),
                                center = Offset(w / 2f, h * 0.42f),
                                radius = w * 0.34f
                            ),
                            center = Offset(w / 2f, h * 0.42f),
                            radius = w * 0.34f
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        // Layered translucent crystal-glass shield emblem
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0x40FFFFFF), Color(0x1A00D4FF), Color(0x1A16223C))
                                    )
                                )
                                .border(0.8.dp, Color(0x55FFFFFF), RoundedCornerShape(26.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = "Protection Shield",
                                tint = if (isProtected) Cyan else Color.White,
                                modifier = Modifier.size(46.dp)
                            )
                        }

                        // Tactile frosted glass pill button
                        Surface(
                            onClick = onToggleProtection,
                            shape = RoundedCornerShape(99.dp),
                            color = if (isProtected) Color(0x3300D4FF) else Color(0x33FFFFFF),
                            border = BorderStroke(
                                0.8.dp,
                                if (isProtected) Color(0x9900D4FF) else GlassBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    if (isProtected) "CONNECTED • $pingText PING" else "DISCONNECTED • $pingText",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = Color.White
                                )
                                Text(
                                    if (isProtected) "TAP TO PAUSE" else "TAP TO ACTIVATE",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.sp,
                                    color = if (isProtected) Cyan else Color(0xB3FFFFFF)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Telemetry Row (3 equal glass cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryCard(
                    label = "QUERIES",
                    value = totalQueries.toString(),
                    valueColor = Color.White,
                    icon = Icons.Outlined.SyncAlt,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenActivity
                )
                TelemetryCard(
                    label = "BLOCKED",
                    value = snapshot.totalBlocked.toString(),
                    valueColor = Coral,
                    icon = Icons.Outlined.Shield,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenActivity
                )
                TelemetryCard(
                    label = "SPEED",
                    value = pingText,
                    valueColor = Cyan,
                    icon = Icons.Outlined.Speed,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenProviders
                )
            }

            // 4. Horizontal Game Modes Carousel
            Text(
                "GAME MODES",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = Color(0x99DCE6FF)
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameModePreset.entries.forEach { mode ->
                    val selected = mode == activeGameMode
                    Surface(
                        onClick = { activeGameMode = mode },
                        shape = RoundedCornerShape(20.dp),
                        color = GlassFill,
                        border = BorderStroke(
                            if (selected) 1.2.dp else 0.8.dp,
                            if (selected) Cyan else GlassBorder
                        ),
                        modifier = Modifier.width(196.dp).height(104.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    mode.tag,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = if (selected) Cyan else Color(0x99DCE6FF)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) Cyan else Color(0x44FFFFFF))
                                )
                            }
                            Column {
                                Text(
                                    mode.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    mode.subtitle,
                                    fontSize = 11.sp,
                                    color = Color(0x99DCE6FF),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 5. Compact Frosted Glass Server Row
            Surface(
                onClick = onOpenProviders,
                shape = RoundedCornerShape(20.dp),
                color = GlassFill,
                border = BorderStroke(0.8.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.Dns,
                            contentDescription = null,
                            tint = Cyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "DNS Server: ${snapshot.activeProvider?.name ?: "Cloudflare"} DoH • ${snapshot.activeBlocklistCount} Blocklists",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = "Open DNS Providers",
                        tint = Color(0x99FFFFFF),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Subtle spacer so content clears the translucent bottom bar
            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}

@Composable
private fun TelemetryCard(
    label: String,
    value: String,
    valueColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = GlassFill,
        border = BorderStroke(0.8.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = valueColor, modifier = Modifier.size(16.dp))
            Text(
                value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
            Text(
                label,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = Color(0x99DCE6FF)
            )
        }
    }
}
