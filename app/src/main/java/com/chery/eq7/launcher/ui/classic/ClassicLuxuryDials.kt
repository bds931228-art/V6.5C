package com.chery.eq7.launcher.ui.classic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.chery.eq7.launcher.model.DriveMode
import com.chery.eq7.launcher.ui.theme.CockpitPalette
import com.chery.eq7.launcher.ui.theme.Eq7Colors

fun DriveMode.toClassicMode(): ClassicDriveMode = when (this) {
    DriveMode.ECO -> ClassicDriveMode.ECO
    DriveMode.COMFORT -> ClassicDriveMode.NORMAL
    DriveMode.SPORT -> ClassicDriveMode.SPORT
}

@Composable
fun ClassicLuxuryLeftDial(
    modifier: Modifier = Modifier,
    palette: CockpitPalette,
    widget: ClassicLeftWidget,
    batteryPercent: Int,
    estimatedRangeKm: Int,
    speedKmh: Int,
    driveMode: DriveMode,
    isArabic: Boolean,
    onSelectWidget: (ClassicLeftWidget) -> Unit
) {
    val classicMode = driveMode.toClassicMode()
    val classicTheme = if (palette.isLight) ClassicAppTheme.DAY else ClassicAppTheme.NIGHT

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                modifier = Modifier.fillMaxSize().padding(2.dp),
                factory = { ctx -> ClassicGaugeView(ctx) },
                update = { view ->
                    view.appTheme = classicTheme
                    view.driveMode = classicMode
                    view.uiScale = ClassicUiScale.NORMAL
                    view.gaugeStyle = ClassicGaugeStyle.DIGITAL
                    when (widget) {
                        ClassicLeftWidget.CLOCK -> {
                            view.kind = ClassicGaugeView.Kind.CLOCK
                            view.subtitle = if (isArabic) "ساعة فاخرة" else "CHRONO"
                            view.value = 0f
                        }
                        ClassicLeftWidget.CHARGE -> {
                            view.kind = ClassicGaugeView.Kind.CHARGE
                            view.maxValue = 100f
                            view.tickCount = 5
                            view.unitLabel = "%"
                            view.subtitle = "${estimatedRangeKm} km"
                            view.isCharging = false
                            view.value = batteryPercent.toFloat()
                        }
                        ClassicLeftWidget.PEDAL -> {
                            view.kind = ClassicGaugeView.Kind.PEDAL
                            view.maxValue = 100f
                            view.tickCount = 5
                            view.unitLabel = "kW"
                            view.subtitle = if (isArabic) "الطاقة" else "POWER"
                            view.value = (speedKmh * 0.45f).coerceIn(0f, 100f)
                        }
                        ClassicLeftWidget.COMPASS -> {
                            view.kind = ClassicGaugeView.Kind.COMPASS
                            view.maxValue = 360f
                            view.tickCount = 8
                            view.unitLabel = "°"
                            view.subtitle = if (isArabic) "البوصلة" else "HEADING"
                            view.value = 24f
                        }
                    }
                    view.invalidate()
                }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        ) {
            val items = listOf(
                ClassicLeftWidget.CLOCK to (if (isArabic) "ساعة" else "CLK"),
                ClassicLeftWidget.CHARGE to (if (isArabic) "شحن" else "SOC"),
                ClassicLeftWidget.PEDAL to (if (isArabic) "طاقة" else "PWR"),
                ClassicLeftWidget.COMPASS to (if (isArabic) "بوصلة" else "HDG")
            )
            items.forEach { (w, label) ->
                val active = widget == w
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) palette.accent else Color(0x28FFFFFF),
                    border = BorderStroke(1.dp, if (active) palette.accent else Color(0x38FFFFFF)),
                    modifier = Modifier.clickable { onSelectWidget(w) }
                ) {
                    Text(
                        text = label,
                        color = if (active) Color(0xFF0C151C) else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ClassicLuxurySpeedDial(
    modifier: Modifier = Modifier,
    palette: CockpitPalette,
    speedKmh: Int,
    gear: String,
    driveMode: DriveMode,
    gaugeStyle: ClassicGaugeStyle,
    isArabic: Boolean,
    onToggleStyle: () -> Unit
) {
    val classicMode = driveMode.toClassicMode()
    val classicTheme = if (palette.isLight) ClassicAppTheme.DAY else ClassicAppTheme.NIGHT

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                modifier = Modifier.fillMaxSize().padding(2.dp),
                factory = { ctx -> ClassicGaugeView(ctx) },
                update = { view ->
                    view.kind = ClassicGaugeView.Kind.SPEED
                    view.appTheme = classicTheme
                    view.driveMode = classicMode
                    view.gaugeStyle = gaugeStyle
                    view.uiScale = ClassicUiScale.NORMAL
                    view.maxValue = 160f
                    view.tickCount = 8
                    view.unitLabel = "km/h"
                    view.subtitle = "GEAR $gear"
                    view.alertThreshold = 120f
                    view.alertActive = speedKmh >= 120
                    view.value = speedKmh.toFloat()
                    view.invalidate()
                }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.accent.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                modifier = Modifier.clickable { onToggleStyle() }
            ) {
                Text(
                    text = when (gaugeStyle) {
                        ClassicGaugeStyle.DIGITAL -> if (isArabic) "النمط: رقمي فاخر" else "Style: DIGITAL"
                        ClassicGaugeStyle.NUMERIC -> if (isArabic) "النمط: كلاسيكي بمؤشر" else "Style: NUMERIC"
                    },
                    color = palette.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}
