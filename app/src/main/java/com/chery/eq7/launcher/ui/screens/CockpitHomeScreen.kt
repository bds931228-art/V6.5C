package com.chery.eq7.launcher.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chery.eq7.launcher.R
import com.chery.eq7.launcher.model.ActiveDropdown
import com.chery.eq7.launcher.model.AppStrings
import com.chery.eq7.launcher.model.CockpitState
import com.chery.eq7.launcher.ui.components.GlassCard
import com.chery.eq7.launcher.ui.map.MapLibre3DCard
import com.chery.eq7.launcher.ui.theme.CockpitLayout
import com.chery.eq7.launcher.ui.theme.CockpitPalette
import com.chery.eq7.launcher.ui.theme.LocalCockpitMetrics
import com.chery.eq7.launcher.ui.classic.ClassicGaugeStyle
import com.chery.eq7.launcher.ui.classic.ClassicLeftWidget
import com.chery.eq7.launcher.ui.classic.ClassicLuxuryLeftDial
import com.chery.eq7.launcher.ui.classic.ClassicLuxurySpeedDial
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CockpitHomeScreen(
    state: CockpitState,
    palette: CockpitPalette,
    strings: AppStrings,
    onToggleDropdown: (ActiveDropdown) -> Unit,
    onToggleMusicPlay: () -> Unit,
    onSelectCity: (String) -> Unit,
    onOpenAddCity: () -> Unit,
    onImportMbtiles: () -> Unit
) {
    var timePair by remember { mutableStateOf(currentHourMinute()) }
    LaunchedEffect(Unit) {
        while (true) {
            timePair = currentHourMinute()
            delay(15_000L)
        }
    }

    AnimatedContent(
        targetState = state.layout,
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) },
        label = "cockpit_layout"
    ) { layout ->
        when (layout) {
            CockpitLayout.SPATIAL_GLASS -> SpatialGlassCockpit(
                state, palette, strings, timePair, onToggleDropdown, onToggleMusicPlay, onSelectCity, onOpenAddCity, onImportMbtiles
            )
            CockpitLayout.DIAGONAL_SPLIT -> SpatialGlassCockpit(
                state, palette, strings, timePair, onToggleDropdown, onToggleMusicPlay, onSelectCity, onOpenAddCity, onImportMbtiles, style = 1
            )
            CockpitLayout.CINEMATIC_HORIZON -> SpatialGlassCockpit(
                state, palette, strings, timePair, onToggleDropdown, onToggleMusicPlay, onSelectCity, onOpenAddCity, onImportMbtiles, style = 2
            )
            CockpitLayout.CLASSIC -> ClassicGaugesCockpit(
                state, palette, strings, timePair, onToggleDropdown, onSelectCity, onOpenAddCity, onImportMbtiles
            )
        }
    }
}

private fun currentHourMinute(): Pair<String, String> {
    val now = Date()
    return SimpleDateFormat("HH", Locale.US).format(now) to SimpleDateFormat("mm", Locale.US).format(now)
}

@Composable
private fun SpatialGlassCockpit(
    state: CockpitState,
    palette: CockpitPalette,
    strings: AppStrings,
    timePair: Pair<String, String>,
    onToggleDropdown: (ActiveDropdown) -> Unit,
    onToggleMusicPlay: () -> Unit,
    onSelectCity: (String) -> Unit,
    onOpenAddCity: () -> Unit,
    onImportMbtiles: () -> Unit,
    style: Int = 0 // 0 spatial glass, 1 diagonal split, 2 cinematic horizon
) {
    val bg = palette.textPrimary.let { if (it.red > 0.5f) Color(0xFF101A28) else Color(0xFFEEF1F5) }
    val ar = state.isArabic
    Box(Modifier.fillMaxSize().background(bg)) {
        // Map on the trailing side, fading into the car stage
        val horizon = style == 2
        Box(Modifier.align(if (horizon) Alignment.TopCenter else Alignment.CenterEnd)
            .fillMaxWidth(if (horizon) 1f else 0.48f).fillMaxHeight(if (horizon) 0.62f else 1f)) {
            MapLibre3DCard(
                modifier = Modifier.fillMaxSize(),
                state = state, palette = palette, strings = strings,
                onSelectCity = onSelectCity, onOpenAddCity = onOpenAddCity, onImportMbtiles = onImportMbtiles
            )
            val fade = listOf(bg, Color.Transparent)
            if (horizon) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(90.dp)
                    .background(Brush.verticalGradient(fade.reversed())))
            } else if (style == 1) {
                // Slanted edge: paint a wedge of the stage colour over the map
                Canvas(Modifier.fillMaxSize()) {
                    val edge = if (ar) size.width else 0f
                    val dir = if (ar) -1f else 1f
                    drawPath(Path().apply {
                        moveTo(edge, 0f); lineTo(edge + dir * size.width * 0.3f, 0f)
                        lineTo(edge, size.height); close()
                    }, bg)
                }
            } else {
                Box(Modifier.align(Alignment.CenterStart).width(90.dp).fillMaxHeight()
                    .background(Brush.horizontalGradient(if (ar) fade.reversed() else fade)))
            }
        }
        Column(Modifier.align(Alignment.TopStart).padding(24.dp)) {
            Text(timePair.first + (if (style == 1) "\n" else ":") + timePair.second,
                color = if (style == 2) Color(0xFFE8C893) else palette.textPrimary,
                fontSize = 60.sp, lineHeight = 62.sp,
                fontWeight = if (style == 1) FontWeight.Bold else FontWeight.Light)
            Spacer(Modifier.height(18.dp))
            Text("${state.speedKmh}", color = palette.textPrimary, fontSize = 64.sp, fontWeight = FontWeight.Bold)
            Text(if (ar) "كم/س" else "km/h", color = palette.textSecondary, fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            SpatialChip("${state.batteryPercent}% • ${state.estimatedRangeKm} " + if (ar) "كم" else "km", palette)
        }
        // Car and tyre chips. Positions follow the physical car, so they stay LTR in Arabic too
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.align(if (style == 2) Alignment.BottomCenter else Alignment.Center)
                .offset(x = when { style == 2 -> 0.dp; ar -> 40.dp; else -> (-40).dp },
                    y = if (style == 2) (-92).dp else 0.dp)
                .fillMaxWidth(if (style == 2) 0.4f else 0.44f).fillMaxHeight(if (style == 2) 0.5f else 0.62f)
                .clickable { onToggleDropdown(ActiveDropdown.VEHICLE) }) {
                Image(painterResource(when (style) {
                    1 -> R.drawable.car_hero_eq7
                    2 -> R.drawable.car_hero_eq7_horizon
                    else -> R.drawable.car_hero_eq7_dark
                }), "Chery eQ7",
                    Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                listOf(
                    Triple("FL", state.tireFL, Alignment.TopStart),
                    Triple("FR", state.tireFR, Alignment.TopEnd),
                    Triple("RL", state.tireRL, Alignment.BottomStart),
                    Triple("RR", state.tireRR, Alignment.BottomEnd)
                ).forEach { (name, tire, place) ->
                    Box(Modifier.align(place)) { SpatialChip("$name  ${tire.bar} bar", palette) }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassCard(modifier = Modifier.weight(1f).height(68.dp), palette = palette, cornerRadius = 16.dp) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(state.currentTrackTitle, color = palette.textPrimary, fontSize = 15.sp, maxLines = 1)
                        Text(state.currentTrackArtist, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1)
                    }
                    IconButton(onClick = onToggleMusicPlay) {
                        Icon(if (state.isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            strings.nowPlaying, tint = palette.textPrimary, modifier = Modifier.size(32.dp))
                    }
                }
            }
            GlassCard(modifier = Modifier.weight(1f).height(68.dp), palette = palette, cornerRadius = 16.dp) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically) {
                    listOf(
                        Icons.Rounded.DirectionsCar to ActiveDropdown.VEHICLE,
                        Icons.Rounded.AcUnit to ActiveDropdown.CLIMATE,
                        Icons.Rounded.Phone to ActiveDropdown.PHONE,
                        Icons.Rounded.Settings to ActiveDropdown.CONTROL_CENTER
                    ).forEach { (icon, menu) ->
                        IconButton(onClick = { onToggleDropdown(menu) }) {
                            Icon(icon, menu.name, tint = palette.textPrimary, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpatialChip(text: String, palette: CockpitPalette) {
    GlassCard(palette = palette, cornerRadius = 14.dp) {
        Text(text, color = palette.textPrimary, fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Composable
private fun ClassicGaugesCockpit(
    state: CockpitState,
    palette: CockpitPalette,
    strings: AppStrings,
    timePair: Pair<String, String>,
    onToggleDropdown: (ActiveDropdown) -> Unit,
    onSelectCity: (String) -> Unit,
    onOpenAddCity: () -> Unit,
    onImportMbtiles: () -> Unit
) {
    val metrics = LocalCockpitMetrics.current
    var leftWidget by remember { mutableStateOf(ClassicLeftWidget.CLOCK) }
    var gaugeStyle by remember { mutableStateOf(ClassicGaugeStyle.DIGITAL) }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = metrics.horizontalGutter, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // v5.1.0 Luxury Left Gauge / Swiss Chronometer Clock / Charge / Power / Compass
        GlassCard(
            modifier = Modifier.weight(metrics.classicGaugeWeight + 0.03f).fillMaxHeight(),
            palette = palette,
            cornerRadius = 24.dp
        ) {
            ClassicLuxuryLeftDial(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
                palette = palette,
                widget = leftWidget,
                batteryPercent = state.batteryPercent,
                estimatedRangeKm = state.estimatedRangeKm,
                speedKmh = state.speedKmh,
                driveMode = state.driveMode,
                isArabic = strings.isArabic,
                onSelectWidget = { leftWidget = it }
            )
        }

        // Center Column: Real MapLibre 3D + Photorealistic Metallic Grey Chery eQ7
        Column(modifier = Modifier.weight(metrics.classicCenterWeight - 0.06f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MapLibre3DCard(
                modifier = Modifier.weight(0.54f).fillMaxWidth(),
                state = state, palette = palette, strings = strings,
                onSelectCity = onSelectCity, onOpenAddCity = onOpenAddCity, onImportMbtiles = onImportMbtiles
            )
            GlassCard(modifier = Modifier.weight(0.46f).fillMaxWidth().clickable { onToggleDropdown(ActiveDropdown.VEHICLE) }, palette = palette) {
                Image(painter = painterResource(R.drawable.car_hero_eq7_dark), contentDescription = "eQ7 Classic", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
            }
        }

        // v5.1.0 60 FPS Luxury Speedometer with Comet Trail & Selectable DIGITAL / NUMERIC style
        GlassCard(
            modifier = Modifier.weight(metrics.classicGaugeWeight + 0.03f).fillMaxHeight(),
            palette = palette,
            cornerRadius = 24.dp
        ) {
            ClassicLuxurySpeedDial(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
                palette = palette,
                speedKmh = state.speedKmh,
                gear = state.gear,
                driveMode = state.driveMode,
                gaugeStyle = gaugeStyle,
                isArabic = strings.isArabic,
                onToggleStyle = {
                    gaugeStyle = if (gaugeStyle == ClassicGaugeStyle.DIGITAL) ClassicGaugeStyle.NUMERIC else ClassicGaugeStyle.DIGITAL
                }
            )
        }
    }
}

@Composable
private fun GaugeDialCard(modifier: Modifier, palette: CockpitPalette, valueText: String, unitText: String, progress: Float, subLabel: String) {
    GlassCard(modifier = modifier, palette = palette, cornerRadius = 24.dp) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(188.dp)) {
                drawArc(palette.cardBorder, 135f, 270f, false, style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawArc(palette.accent.copy(alpha = 0.28f), 135f, 270f * progress, false, style = Stroke(width = 24f, cap = StrokeCap.Round))
                drawArc(palette.accent, 135f, 270f * progress, false, style = Stroke(width = 14f, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(subLabel, color = palette.textSecondary, fontSize = 12.sp)
                Text(valueText, color = palette.textPrimary, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(unitText, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun QuickCockpitTile(
    modifier: Modifier,
    palette: CockpitPalette,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val metrics = LocalCockpitMetrics.current
    GlassCard(modifier = modifier.height(metrics.quickTileHeight).clickable { onClick() }, palette = palette, cornerRadius = 16.dp) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = palette.accent, modifier = Modifier.size(22.dp))
            Column {
                Text(title, color = palette.textSecondary, fontSize = 11.sp, maxLines = 1)
                Text(subtitle, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
