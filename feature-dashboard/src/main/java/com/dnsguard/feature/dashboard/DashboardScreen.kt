package com.dnsguard.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnsguard.core.DashboardSnapshot
import com.dnsguard.core.ProtectionState

private val MidnightTop = Color(0xFF070B19)
private val SapphireBottom = Color(0xFF0E1A36)
private val GlassFill = Color(0xA616223C)
private val GlassStrong = Color(0xCC111C33)
private val GlassBorder = Color(0x2EFFFFFF)
private val Cyan = Color(0xFF00D4FF)
private val Coral = Color(0xFFFF453A)

enum class GameModePreset(val title: String, val subtitle: String, val tag: String) {
    OPEN_WORLD("Open World Turbo", "Balanced • Low jitter", "ACTIVE"),
    COMPETITIVE_FPS("Competitive FPS", "Lowest DNS latency", "LOW PING"),
    CLOUD_GAMING("Cloud Gaming", "Stable stream routes", "STREAM")
}

@Composable
fun DashboardScreen(
    snapshot: DashboardSnapshot,
    onToggleProtection: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenBlocklists: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenSettings: () -> Unit,
    heroBackground: Painter? = null,
    modeBackgrounds: Map<GameModePreset, Painter> = emptyMap()
) {
    var selectedMode by remember { mutableStateOf(GameModePreset.OPEN_WORLD) }
    val isActive = snapshot.protectionState == ProtectionState.PROTECTED
    val isBusy = snapshot.protectionState == ProtectionState.CONNECTING || snapshot.protectionState == ProtectionState.RECONNECTING
    val pingText = snapshot.averageLatencyMs?.let { "$it ms" } ?: "—"
    val totalQueries = snapshot.totalAllowed + snapshot.totalBlocked

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MidnightTop, Color(0xFF0A132B), SapphireBottom)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Dynamic Island live status pill
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC0D162B),
                    border = BorderStroke(0.8.dp, if (isActive) Cyan.copy(alpha = 0.45f) else GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isActive) Cyan else Color(0xFF6B7C9D))
                        )
                        Text(
                            text = if (isActive) "$pingText  •  ULTRA LINK" else snapshot.protectionState.name,
                            fontFamily = FontFamily.SansSerif,
                            fontStyle = FontStyle.Normal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // Header: Large Title + ARCADE PRO badge + circular Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DNS Guard",
                        fontFamily = FontFamily.SansSerif,
                        fontStyle = FontStyle.Normal,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x3300D4FF),
                        border = BorderStroke(0.8.dp, Cyan.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "ARCADE PRO",
                            fontFamily = FontFamily.SansSerif,
                            fontStyle = FontStyle.Normal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = Cyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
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

            // 2. Spatial Hero Card with real Crystal Shield artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF0A142C))
                    .border(
                        width = 0.9.dp,
                        color = if (isActive) Cyan.copy(alpha = 0.35f) else GlassBorder,
                        shape = RoundedCornerShape(26.dp)
                    )
            ) {
                if (heroBackground != null) {
                    Image(
                        painter = heroBackground,
                        contentDescription = "Crystal Glass Shield",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle sapphire gradient scrim for pill contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x1A070B19),
                                        Color(0x1A070B19),
                                        Color(0xB3070B19)
                                    )
                                )
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    listOf(Cyan.copy(alpha = 0.25f), Color(0xFF0B1733))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = Cyan,
                            modifier = Modifier.size(68.dp)
                        )
                    }
                }

                // Floating Frosted Glass Pill Toggle
                Surface(
                    onClick = onToggleProtection,
                    shape = CircleShape,
                    color = if (isActive) Color(0xCC0D2942) else Color(0xCC16223C),
                    border = BorderStroke(1.dp, if (isActive) Cyan.copy(alpha = 0.85f) else GlassBorder),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 30.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when {
                                isActive -> "CONNECTED  •  $pingText PING"
                                isBusy -> "CONNECTING..."
                                else -> "PROTECTION PAUSED"
                            },
                            fontFamily = FontFamily.SansSerif,
                            fontStyle = FontStyle.Normal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isActive) "TAP TO PAUSE" else "TAP TO ENABLE",
                            fontFamily = FontFamily.SansSerif,
                            fontStyle = FontStyle.Normal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = if (isActive) Cyan else Color(0xB3DCE6FF)
                        )
                    }
                }
            }

            // 3. Telemetry Row (3 equal translucent glass cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryCard(
                    label = "QUERIES",
                    value = "$totalQueries",
                    valueColor = Color.White,
                    icon = Icons.Outlined.SyncAlt,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenActivity
                )
                TelemetryCard(
                    label = "BLOCKED",
                    value = "${snapshot.totalBlocked}",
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

            // 4. Game Modes Carousel with real illustrated artwork
            Text(
                text = "GAME MODES",
                fontFamily = FontFamily.SansSerif,
                fontStyle = FontStyle.Normal,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = Color(0xB3DCE6FF),
                modifier = Modifier.padding(top = 2.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameModePreset.entries.forEach { mode ->
                    val selected = mode == selectedMode
                    val bgPainter = modeBackgrounds[mode]
                    Box(
                        modifier = Modifier
                            .width(154.dp)
                            .height(126.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(GlassFill)
                            .border(
                                width = if (selected) 1.5.dp else 0.8.dp,
                                color = if (selected) Cyan else GlassBorder,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedMode = mode }
                    ) {
                        if (bgPainter != null) {
                            Image(
                                painter = bgPainter,
                                contentDescription = mode.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0x66070B19),
                                            Color(0xEB070B19)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) Cyan.copy(alpha = 0.25f) else Color(0x66070B19),
                                border = BorderStroke(
                                    0.7.dp,
                                    if (selected) Cyan.copy(alpha = 0.8f) else Color(0x33FFFFFF)
                                )
                            ) {
                                Text(
                                    text = if (selected) "ACTIVE" else mode.tag,
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp,
                                    color = if (selected) Cyan else Color(0xFFDCE6FF),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = mode.title,
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mode.subtitle,
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 10.sp,
                                    color = Color(0xFF00D4FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 5. Server Bar
            Surface(
                onClick = onOpenProviders,
                shape = RoundedCornerShape(18.dp),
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
                            text = "DNS: ${snapshot.activeProvider.name}  •  ${snapshot.activeBlocklistCount} Blocklists",
                            fontFamily = FontFamily.SansSerif,
                            fontStyle = FontStyle.Normal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = Color(0xB3DCE6FF)
                    )
                }
            }
        }

        // Translucent Frosted Glass Bottom Navigation Bar
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassStrong,
            border = BorderStroke(0.8.dp, GlassBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(Icons.Outlined.Home, "Home", active = true, onClick = {})
                BottomNavItem(Icons.Outlined.BarChart, "Activity", active = false, onClick = onOpenActivity)
                BottomNavItem(Icons.Outlined.Shield, "Rules", active = false, onClick = onOpenBlocklists)
                BottomNavItem(Icons.Outlined.Settings, "Settings", active = false, onClick = onOpenSettings)
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Color(0x2B00D4FF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Cyan else Color(0x99DCE6FF),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontFamily = FontFamily.SansSerif,
            fontStyle = FontStyle.Normal,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) Cyan else Color(0x99DCE6FF)
        )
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
                text = value,
                fontFamily = FontFamily.SansSerif,
                fontStyle = FontStyle.Normal,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = label,
                fontFamily = FontFamily.SansSerif,
                fontStyle = FontStyle.Normal,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = Color(0xA6DCE6FF)
            )
        }
    }
}
