package com.chery.eq7.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chery.eq7.launcher.R
import com.chery.eq7.launcher.model.ActiveDropdown
import com.chery.eq7.launcher.model.AppStrings
import com.chery.eq7.launcher.model.CockpitState
import com.chery.eq7.launcher.model.MainDestination
import com.chery.eq7.launcher.ui.theme.CockpitLayout
import com.chery.eq7.launcher.ui.theme.CockpitPalette
import com.chery.eq7.launcher.ui.theme.Eq7Colors
import com.chery.eq7.launcher.ui.theme.LocalCockpitMetrics
import java.util.Locale

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    palette: CockpitPalette,
    cornerRadius: Dp = 20.dp,
    accentHighlight: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (accentHighlight) palette.accent else palette.cardBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "border"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.cardSurface)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(cornerRadius)),
        content = content
    )
}

@Composable
fun DropdownGlassPanel(
    modifier: Modifier = Modifier,
    accent: Color = Eq7Colors.CyanAccent,
    content: @Composable ColumnScope.() -> Unit
) {
    val metrics = LocalCockpitMetrics.current
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .heightIn(max = metrics.dropdownMaxHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(Eq7Colors.DropdownBrush)
            .border(
                BorderStroke(
                    1.2.dp,
                    Brush.verticalGradient(listOf(accent.copy(alpha = 0.6f), Eq7Colors.DropdownBorder))
                ),
                RoundedCornerShape(24.dp)
            )
            .verticalScroll(scrollState)
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 10.dp)
                .width(44.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.45f))
        )
        content()
    }
}

@Composable
fun TopStatusBar(
    state: CockpitState,
    palette: CockpitPalette,
    strings: AppStrings,
    onToggleDropdown: (ActiveDropdown) -> Unit,
    onCycleLayout: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val metrics = LocalCockpitMetrics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(metrics.topBarHeight)
            .padding(horizontal = metrics.horizontalGutter),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(
                painter = painterResource(R.drawable.ic_eq7_launcher),
                contentDescription = "eQ7",
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onToggleDropdown(ActiveDropdown.VEHICLE) }
            )
            Text(
                text = "CHERY eQ7",
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.2.sp
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                modifier = Modifier.clickable { onCycleLayout() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.DashboardCustomize, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = when (state.layout) {
                            CockpitLayout.SPATIAL_GLASS -> strings.spatialGlass
                            CockpitLayout.DIAGONAL_SPLIT -> strings.diagonalSplit
                            CockpitLayout.CINEMATIC_HORIZON -> strings.cinematicHorizon
                            CockpitLayout.CLASSIC -> strings.classic
                        },
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, Eq7Colors.EmeraldGreen.copy(alpha = 0.55f)),
                modifier = Modifier.clickable { onToggleDropdown(ActiveDropdown.CLIMATE) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Air, null, tint = Eq7Colors.EmeraldGreen, modifier = Modifier.size(14.dp))
                    Text("PM2.5 ${state.pm25Value}", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                modifier = Modifier.clickable { onToggleDropdown(ActiveDropdown.VEHICLE) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.BatteryChargingFull, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                    Text(
                        "${state.batteryPercent}% • ${state.estimatedRangeKm} km",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            IconButton(onClick = { onToggleDropdown(ActiveDropdown.CONTROL_CENTER) }, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = strings.controlCenter,
                    tint = if (state.activeDropdown == ActiveDropdown.CONTROL_CENTER) palette.accent else palette.textPrimary
                )
            }

            Icon(
                Icons.Rounded.Wifi, null,
                tint = if (state.wifiEnabled) palette.accent else palette.textSecondary.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp).clickable { onToggleDropdown(ActiveDropdown.CONTROL_CENTER) }
            )
            Icon(
                Icons.Rounded.Bluetooth, null,
                tint = if (state.bluetoothEnabled) palette.accent else palette.textSecondary.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp).clickable { onToggleDropdown(ActiveDropdown.PHONE) }
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.clickable { onToggleLanguage() }
            ) {
                Text(
                    text = if (state.isArabic) "EN" else "عربي",
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun PersistentBottomDock(
    state: CockpitState,
    palette: CockpitPalette,
    strings: AppStrings,
    onHomeClick: () -> Unit,
    onAppsClick: () -> Unit,
    onFilesClick: () -> Unit,
    onToggleDropdown: (ActiveDropdown) -> Unit,
    onDriverTempDelta: (Float) -> Unit,
    onToggleFrontDefrost: () -> Unit
) {
    val metrics = LocalCockpitMetrics.current
    val dockBg = if (palette.isLight) Color(0xECF1F5F9) else Color(0xED111C26)
    val dockBorder = if (palette.isLight) Color(0x6694A3B8) else Color(0x4022D3EE)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(metrics.bottomDockHeight)
            .padding(horizontal = metrics.horizontalGutter, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = dockBg,
        border = BorderStroke(1.dp, dockBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { onDriverTempDelta(-0.5f) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = palette.textSecondary)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleDropdown(ActiveDropdown.CLIMATE) }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "AC°%.1f", state.driverTemp),
                        color = if (state.acPower) palette.accent else palette.textSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = if (state.acAuto) "AUTO" else "FAN ${state.fanSpeed}",
                        color = palette.textSecondary,
                        fontSize = 10.sp
                    )
                }
                IconButton(onClick = { onDriverTempDelta(0.5f) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, null, tint = palette.textSecondary)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DockActionIcon(Icons.Rounded.Toys, state.activeDropdown == ActiveDropdown.CLIMATE, palette.accent, palette.textPrimary) {
                    onToggleDropdown(ActiveDropdown.CLIMATE)
                }
                DockActionIcon(Icons.Rounded.AirlineSeatReclineNormal, state.driverSeatHeat > 0 || state.driverSeatVent > 0, Eq7Colors.AmberAccent, palette.textPrimary) {
                    onToggleDropdown(ActiveDropdown.CLIMATE)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DockActionIcon(Icons.Rounded.Apps, state.destination == MainDestination.MY_APPS, palette.accent, palette.textPrimary, onAppsClick)
                Box(
                    modifier = Modifier
                        .size(metrics.dockHomeSize)
                        .clip(CircleShape)
                        .background(
                            if (state.destination == MainDestination.HOME && state.activeDropdown == ActiveDropdown.NONE)
                                palette.accent else palette.accentSoft
                        )
                        .clickable { onHomeClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Home, contentDescription = "Home",
                        tint = if (state.destination == MainDestination.HOME && state.activeDropdown == ActiveDropdown.NONE)
                            Color(0xFF0C151C) else palette.textPrimary,
                        modifier = Modifier.size(metrics.dockIconGlyphSize + 2.dp)
                    )
                }
                DockActionIcon(Icons.Rounded.DirectionsCar, state.activeDropdown == ActiveDropdown.VEHICLE, palette.accent, palette.textPrimary) {
                    onToggleDropdown(ActiveDropdown.VEHICLE)
                }
                DockActionIcon(Icons.Rounded.FolderOpen, state.destination == MainDestination.FILE_MANAGER, palette.accent, palette.textPrimary, onFilesClick)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DockActionIcon(Icons.Rounded.Call, state.activeDropdown == ActiveDropdown.PHONE, Eq7Colors.EmeraldGreen, palette.textPrimary) {
                    onToggleDropdown(ActiveDropdown.PHONE)
                }
                DockActionIcon(Icons.Rounded.HeatPump, state.frontDefrost, Eq7Colors.AmberAccent, palette.textPrimary, onToggleFrontDefrost)
                DockActionIcon(Icons.Rounded.VolumeUp, state.activeDropdown == ActiveDropdown.CONTROL_CENTER, palette.accent, palette.textPrimary) {
                    onToggleDropdown(ActiveDropdown.CONTROL_CENTER)
                }
            }
        }
    }
}

@Composable
private fun DockActionIcon(
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    inactiveColor: Color,
    onClick: () -> Unit
) {
    val metrics = LocalCockpitMetrics.current
    Box(
        modifier = Modifier
            .size(metrics.dockIconBoxSize)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (active) 1.dp else 0.dp,
                color = if (active) accent.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (active) accent else inactiveColor, modifier = Modifier.size(metrics.dockIconGlyphSize))
    }
}
