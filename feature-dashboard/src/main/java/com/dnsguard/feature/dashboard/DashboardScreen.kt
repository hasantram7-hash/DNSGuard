package com.dnsguard.feature.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import kotlin.math.cos
import kotlin.math.sin

enum class GameModePreset(val title: String, val subtitle: String, val tag: String) {
    OPEN_WORLD("Open World Turbo", "Balanced • Low jitter", "BALANCED"),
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
    modeBackgrounds: Map<GameModePreset, Painter> = emptyMap(),
    shieldLogo: Painter? = null
) {
    var selectedMode by remember { mutableStateOf(GameModePreset.OPEN_WORLD) }
    val cs = MaterialTheme.colorScheme
    val isActive = snapshot.protectionState == ProtectionState.PROTECTED
    val isBusy = snapshot.protectionState == ProtectionState.CONNECTING
    val pingText = snapshot.averageLatencyMs?.let { "$it ms" } ?: "—"
    val totalQueries = snapshot.totalAllowed + snapshot.totalBlocked
    val blockRatio = if (totalQueries > 0L) (snapshot.totalBlocked.toFloat() / totalQueries.toFloat()).coerceIn(0f, 1f) else 0f
    val accent = cs.primary
    val warn = Color(0xFFF59E0B)
    val dialColor = when {
        isActive -> accent
        isBusy -> warn
        else -> cs.onSurfaceVariant.copy(alpha = 0.45f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Clean title + Live status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "DNS Guard",
                        fontFamily = FontFamily.SansSerif,
                        fontStyle = FontStyle.Normal,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground
                    )
                    Text(
                        text = "${snapshot.activeProvider?.name ?: "Cloudflare DoH"} • On-device filter",
                        fontFamily = FontFamily.SansSerif,
                        fontStyle = FontStyle.Normal,
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = cs.surface,
                    border = BorderStroke(0.8.dp, cs.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dialColor)
                        )
                        Text(
                            text = when {
                                isActive -> pingText
                                isBusy -> "Connecting"
                                else -> "Paused"
                            },
                            fontFamily = FontFamily.SansSerif,
                            fontStyle = FontStyle.Normal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) accent else cs.onSurfaceVariant
                        )
                    }
                }
            }

            // Centerpiece: Live Animated Orbital Shield Dial
            OrbitalShieldDial(
                isActive = isActive,
                isBusy = isBusy,
                accentColor = dialColor,
                surfaceColor = cs.surface,
                ringLineColor = cs.onSurface.copy(alpha = 0.14f),
                stateTitle = when {
                    isActive -> "Shield Active"
                    isBusy -> "Securing DNS…"
                    snapshot.protectionState == ProtectionState.PERMISSION_REQUIRED -> "VPN Permission Needed"
                    snapshot.protectionState == ProtectionState.NETWORK_UNAVAILABLE -> "No Internet"
                    snapshot.protectionState == ProtectionState.ERROR -> "Connection Error"
                    else -> "Protection Paused"
                },
                stateSubtitle = when {
                    isActive -> "Tap the dial to pause local DNS filtering"
                    isBusy -> "Establishing encrypted DoH route"
                    !snapshot.lastErrorMessage.isNullOrBlank() -> snapshot.lastErrorMessage!!
                    else -> "Tap the dial to start local DNS filtering"
                },
                titleColor = cs.onBackground,
                subtitleColor = cs.onSurfaceVariant,
                shieldLogo = shieldLogo ?: heroBackground,
                onClick = onToggleProtection
            )

            // Asymmetric Bento Telemetry (100% REAL database values — zero demo data)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Featured Blocked card with real block-rate progress bar
                Surface(
                    onClick = onOpenActivity,
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surface,
                    border = BorderStroke(0.8.dp, cs.outline),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(126.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${snapshot.totalBlocked}",
                                fontFamily = FontFamily.SansSerif,
                                fontStyle = FontStyle.Normal,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.error,
                                maxLines = 1,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = "BLOCKED TODAY",
                                fontFamily = FontFamily.SansSerif,
                                fontStyle = FontStyle.Normal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(cs.error.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(blockRatio)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(cs.error)
                                )
                            }
                            Text(
                                text = if (totalQueries > 0L) "${(blockRatio * 100).toInt()}% of live queries" else "Waiting for live queries",
                                fontFamily = FontFamily.SansSerif,
                                fontStyle = FontStyle.Normal,
                                fontSize = 10.sp,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Stacked Queries & Speed cards
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenActivity,
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        border = BorderStroke(0.8.dp, cs.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "$totalQueries",
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onBackground,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = "QUERIES",
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }

                    Surface(
                        onClick = onOpenProviders,
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        border = BorderStroke(0.8.dp, cs.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = pingText,
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = "SPEED",
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = snapshot.activeProvider?.protocol?.label ?: "DoH",
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Game Modes Carousel (Real custom banners)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GAME MODES",
                    fontFamily = FontFamily.SansSerif,
                    fontStyle = FontStyle.Normal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = selectedMode.title,
                    fontFamily = FontFamily.SansSerif,
                    fontStyle = FontStyle.Normal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                GameModePreset.entries.forEach { mode ->
                    val selected = mode == selectedMode
                    val bgPainter = modeBackgrounds[mode]
                    Box(
                        modifier = Modifier
                            .width(156.dp)
                            .height(122.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(cs.surface)
                            .border(
                                width = if (selected) 1.5.dp else 0.8.dp,
                                color = if (selected) accent else cs.outline,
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
                                            Color(0x5509090B),
                                            Color(0xEB09090B)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(11.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (selected) accent else Color(0x6609090B)
                            ) {
                                Text(
                                    text = if (selected) "ACTIVE" else mode.tag,
                                    fontFamily = FontFamily.SansSerif,
                                    fontStyle = FontStyle.Normal,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = if (selected) Color(0xFF052E16) else Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF34D399),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Server Bar
            Surface(
                onClick = onOpenProviders,
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(0.8.dp, cs.outline),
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
                        Icon(Icons.Outlined.Dns, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "${snapshot.activeProvider?.name ?: "Cloudflare DoH"} • ${snapshot.activeBlocklistCount} Blocklists",
                                fontFamily = FontFamily.SansSerif,
                                fontStyle = FontStyle.Normal,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Local-first • Zero Firebase • Zero cloud DB",
                                fontFamily = FontFamily.SansSerif,
                                fontStyle = FontStyle.Normal,
                                fontSize = 11.sp,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
                }
            }
        }

        // Floating Pill Bottom Navigation Bar
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface.copy(alpha = 0.96f),
            border = BorderStroke(0.8.dp, cs.outline),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp),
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
private fun OrbitalShieldDial(
    isActive: Boolean,
    isBusy: Boolean,
    accentColor: Color,
    surfaceColor: Color,
    ringLineColor: Color,
    stateTitle: String,
    stateSubtitle: String,
    titleColor: Color,
    subtitleColor: Color,
    shieldLogo: Painter?,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "orbital_dial")

    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBusy) 900 else 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )
    val dashAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBusy) 2200 else 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dash"
    )
    val dotAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot"
    )
    val ripple1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "r1"
    )
    val ripple2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, delayMillis = 930, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "r2"
    )
    val breathe by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.035f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val grayMatrix = remember { ColorMatrix().apply { setToSaturation(0.15f) } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f

                // Soft ambient halo (Emerald when active, zero blue neon)
                if (isActive || isBusy) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                            center = center,
                            radius = maxR
                        ),
                        radius = maxR,
                        center = center
                    )
                }

                // Expanding sonar pulse ripples when active
                if (isActive) {
                    listOf(ripple1, ripple2).forEach { p ->
                        val r = maxR * (0.58f + p * 0.42f)
                        drawCircle(
                            color = accentColor.copy(alpha = (1f - p) * 0.45f),
                            radius = r,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Counter-rotating dashed orbital track
                rotate(degrees = if (isActive || isBusy) dashAngle else 0f, pivot = center) {
                    drawCircle(
                        color = if (isActive || isBusy) accentColor.copy(alpha = 0.40f) else ringLineColor,
                        radius = maxR * 0.90f,
                        center = center,
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                        )
                    )
                }

                // Sweeping radar arc
                if (isActive || isBusy) {
                    val sweepRadius = maxR * 0.78f
                    rotate(degrees = sweepAngle, pivot = center) {
                        drawArc(
                            color = accentColor.copy(alpha = if (isBusy) 0.85f else 0.55f),
                            startAngle = 0f,
                            sweepAngle = if (isBusy) 110f else 70f,
                            useCenter = false,
                            topLeft = Offset(center.x - sweepRadius, center.y - sweepRadius),
                            size = Size(sweepRadius * 2f, sweepRadius * 2f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Orbiting satellite dot
                if (isActive) {
                    val orbitR = maxR * 0.90f
                    val rad = Math.toRadians(dotAngle.toDouble())
                    val dotPos = Offset(
                        x = center.x + (orbitR * cos(rad)).toFloat(),
                        y = center.y + (orbitR * sin(rad)).toFloat()
                    )
                    drawCircle(color = accentColor.copy(alpha = 0.28f), radius = 8.dp.toPx(), center = dotPos)
                    drawCircle(color = accentColor, radius = 3.8.dp.toPx(), center = dotPos)
                }
            }

            // Central tactile shield button
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = surfaceColor,
                border = BorderStroke(
                    width = if (isActive || isBusy) 2.dp else 1.2.dp,
                    color = accentColor
                ),
                shadowElevation = if (isActive) 12.dp else 4.dp,
                modifier = Modifier
                    .size(132.dp)
                    .scale(if (isActive) breathe else 1f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (shieldLogo != null) {
                        Image(
                            painter = shieldLogo,
                            contentDescription = stateTitle,
                            contentScale = ContentScale.Fit,
                            colorFilter = if (!isActive && !isBusy) ColorFilter.colorMatrix(grayMatrix) else null,
                            modifier = Modifier
                                .size(116.dp)
                                .padding(2.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = stateTitle,
                            tint = accentColor,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stateTitle,
            fontFamily = FontFamily.SansSerif,
            fontStyle = FontStyle.Normal,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = titleColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stateSubtitle,
            fontFamily = FontFamily.SansSerif,
            fontStyle = FontStyle.Normal,
            fontSize = 12.sp,
            color = subtitleColor
        )
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) cs.secondary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) cs.onSecondary else cs.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            fontFamily = FontFamily.SansSerif,
            fontStyle = FontStyle.Normal,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) cs.onSecondary else cs.onSurfaceVariant
        )
    }
}
