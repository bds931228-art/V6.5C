package com.chery.eq7.launcher.ui.dropdowns

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chery.eq7.launcher.R
import com.chery.eq7.launcher.model.*
import com.chery.eq7.launcher.ui.components.DropdownGlassPanel
import com.chery.eq7.launcher.ui.theme.Eq7Colors
import com.chery.eq7.launcher.ui.theme.LocalCockpitMetrics
import com.chery.eq7.launcher.viewmodel.CockpitViewModel
import java.util.Locale

@Composable
fun DropdownOverlayHost(
    state: CockpitState,
    strings: AppStrings,
    vm: CockpitViewModel
) {
    AnimatedVisibility(
        visible = state.activeDropdown != ActiveDropdown.NONE,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 4 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { -it / 4 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Eq7Colors.DropdownScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { vm.closeDropdown() },
            contentAlignment = Alignment.TopCenter
        ) {
            val metrics = LocalCockpitMetrics.current
            Box(
                modifier = Modifier
                    .padding(
                        top = metrics.dropdownTopPadding,
                        start = metrics.horizontalGutter,
                        end = metrics.horizontalGutter,
                        bottom = metrics.dropdownBottomPadding
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                when (state.activeDropdown) {
                    ActiveDropdown.CLIMATE -> ClimateDropdown(state, strings, vm)
                    ActiveDropdown.CONTROL_CENTER -> ControlCenterDropdown(state, strings, vm)
                    ActiveDropdown.PHONE -> PhoneDialDropdown(state, strings, vm)
                    ActiveDropdown.VEHICLE -> VehicleAppsDropdown(state, strings, vm)
                    ActiveDropdown.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun ClimateDropdown(state: CockpitState, strings: AppStrings, vm: CockpitViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val metrics = LocalCockpitMetrics.current
    DropdownGlassPanel(modifier = Modifier.fillMaxWidth(metrics.dropdownWidthFraction)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.climateAndComfort, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(strings.acTab, strings.seatsTab, strings.scentTab).forEachIndexed { idx, label ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selectedTab == idx) Eq7Colors.CyanAccent else Color(0x33FFFFFF),
                        modifier = Modifier.clickable { selectedTab = idx }
                    ) {
                        Text(
                            label,
                            color = if (selectedTab == idx) Color(0xFF0C151C) else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x2810B981),
                    border = BorderStroke(1.dp, Eq7Colors.EmeraldGreen.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable { vm.toggleAqs() }
                ) {
                    Text(
                        "${strings.aqsLabel}: PM2.5 ${state.pm25Value}",
                        color = Eq7Colors.EmeraldGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                IconButton(onClick = { vm.toggleAcSubSettings(!state.showAcSubSettings) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Settings, null, tint = Eq7Colors.CyanAccent)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (selectedTab) {
            0 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TempStepperColumn(strings.driverSeat, state.driverTemp, { vm.adjustDriverTemp(-0.5f) }, { vm.adjustDriverTemp(0.5f) })

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Visual Cabin Airflow Selector with 4 Custom Vector Icons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val airflowOptions = listOf(
                                Triple(AirflowMode.FACE, R.drawable.ic_eq7_airflow_face, if (strings.isArabic) "الوجه" else "Face"),
                                Triple(AirflowMode.FACE_FEET, R.drawable.ic_eq7_airflow_face_feet, if (strings.isArabic) "وجه وأقدام" else "Dual"),
                                Triple(AirflowMode.FEET, R.drawable.ic_eq7_airflow_feet, if (strings.isArabic) "الأقدام" else "Feet"),
                                Triple(AirflowMode.WINDSHIELD, R.drawable.ic_eq7_airflow_windshield, if (strings.isArabic) "الزجاج" else "Defrost")
                            )
                            airflowOptions.forEach { (mode, iconRes, label) ->
                                val active = state.airflowMode == mode && state.acPower
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) Eq7Colors.CyanAccent.copy(alpha = 0.22f) else Color(0x18FFFFFF),
                                    border = BorderStroke(1.2.dp, if (active) Eq7Colors.CyanAccent else Color(0x30FFFFFF)),
                                    modifier = Modifier.weight(1f).clickable { vm.setAirflowMode(mode) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Image(
                                            painter = painterResource(iconRes),
                                            contentDescription = label,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            label,
                                            color = if (active) Eq7Colors.CyanAccent else Color(0xFFCBD5E1),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Fan Speed Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Toys, null, tint = Eq7Colors.CyanAccent, modifier = Modifier.size(18.dp))
                            Slider(
                                value = state.fanSpeed.toFloat(),
                                onValueChange = { vm.setFanSpeed(it.toInt()) },
                                valueRange = 0f..7f,
                                steps = 6,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = Eq7Colors.CyanAccent, activeTrackColor = Eq7Colors.CyanAccent)
                            )
                            Text("${state.fanSpeed}/7", color = Eq7Colors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToggleChipButton("A/C", state.acPower, Eq7Colors.CyanAccent) { vm.toggleAcPower() }
                            ToggleChipButton(strings.autoLabel, state.acAuto, Eq7Colors.CyanAccent) { vm.toggleAcAuto() }
                            ToggleChipButton(strings.syncLabel, state.acSync, Eq7Colors.CyanAccent) { vm.toggleAcSync() }
                            ToggleChipButton(strings.recircLabel, state.acRecirculate, Eq7Colors.CyanAccent) { vm.toggleAcRecirc() }
                            ToggleChipButton(strings.defrostFront, state.frontDefrost, Eq7Colors.AmberAccent) { vm.toggleFrontDefrost() }
                            ToggleChipButton(strings.defrostRear, state.rearDefrost, Eq7Colors.AmberAccent) { vm.toggleRearDefrost() }
                        }
                    }

                    TempStepperColumn(strings.passengerSeat, state.passengerTemp, { vm.adjustPassengerTemp(-0.5f) }, { vm.adjustPassengerTemp(0.5f) })
                }
            }
            1 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ErgonomicSeatVisualCard(
                        label = strings.driverSeat,
                        heat = state.driverSeatHeat,
                        vent = state.driverSeatVent,
                        isArabic = strings.isArabic,
                        onHeat = { vm.cycleDriverSeatHeat() },
                        onVent = { vm.cycleDriverSeatVent() }
                    )

                    // Center Steering Wheel Heating Visual
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (state.steeringHeat) Eq7Colors.AmberAccent.copy(alpha = 0.16f) else Color(0x18FFFFFF),
                        border = BorderStroke(1.2.dp, if (state.steeringHeat) Eq7Colors.AmberAccent else Color(0x30FFFFFF)),
                        modifier = Modifier.width(154.dp).clickable { vm.toggleSteeringHeat() }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(66.dp)) {
                                if (state.steeringHeat) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawCircle(
                                            brush = Brush.radialGradient(listOf(Eq7Colors.AmberAccent.copy(alpha = 0.45f), Color.Transparent)),
                                            radius = size.minDimension * 0.55f
                                        )
                                    }
                                }
                                Icon(
                                    painter = painterResource(R.drawable.ic_eq7_steering_wheel),
                                    contentDescription = strings.steeringHeat,
                                    tint = if (state.steeringHeat) Eq7Colors.AmberAccent else Color(0xFFCBD5E1),
                                    modifier = Modifier.size(52.dp)
                                )
                            }
                            Text(strings.steeringHeat, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                if (state.steeringHeat) (if (strings.isArabic) "مُفعّل" else "ON") else (if (strings.isArabic) "متوقف" else "OFF"),
                                color = if (state.steeringHeat) Eq7Colors.AmberAccent else Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    ErgonomicSeatVisualCard(
                        label = strings.passengerSeat,
                        heat = state.passengerSeatHeat,
                        vent = state.passengerSeatVent,
                        isArabic = strings.isArabic,
                        onHeat = { vm.cyclePassengerSeatHeat() },
                        onVent = { vm.cyclePassengerSeatVent() }
                    )
                }
            }
            2 -> {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Triple(1, if (strings.isArabic) "نسيم المحيط" else "Ocean Breeze", "1 • Fresh"),
                            Triple(2, if (strings.isArabic) "خشب الأرز" else "Cedar Wood", "2 • Warm"),
                            Triple(3, if (strings.isArabic) "الشاي الأبيض" else "White Tea", "3 • Zen")
                        ).forEach { (idx, name, sub) ->
                            val active = state.scentCartridge == idx && state.scentEnabled
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (active) Eq7Colors.CyanAccent.copy(alpha = 0.22f) else Color(0x1AFFFFFF),
                                border = BorderStroke(1.2.dp, if (active) Eq7Colors.CyanAccent else Color(0x30FFFFFF)),
                                modifier = Modifier.weight(1f).clickable { vm.setScentCartridge(idx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_eq7_scent_capsule),
                                        contentDescription = name,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Column {
                                        Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(sub, color = if (active) Eq7Colors.CyanAccent else Color(0xFF94A3B8), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${strings.scentIntensity}: ${state.scentLevel}/3", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        (0..3).forEach { lvl ->
                            ToggleChipButton(if (lvl == 0) "OFF" else "L$lvl", state.scentLevel == lvl, Eq7Colors.CyanAccent) {
                                vm.setScentLevel(lvl)
                            }
                        }
                    }
                }
            }
        }

        if (state.showAcSubSettings) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0x28FFFFFF))
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${strings.acSettings}: Auto-Dry Evaporator • Smart AQS Purify • Tunnel Recirc", color = Color(0xFF94A3B8), fontSize = 11.sp)
                TextButton(onClick = { vm.bridge.openOemVehicleSettings() }) {
                    Text(strings.oemSettings, color = Eq7Colors.CyanAccent, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ErgonomicSeatVisualCard(
    label: String,
    heat: Int,
    vent: Int,
    isArabic: Boolean,
    onHeat: () -> Unit,
    onVent: () -> Unit
) {
    val activeGlowColor = when {
        heat > 0 -> Eq7Colors.AmberAccent
        vent > 0 -> Eq7Colors.CyanAccent
        else -> Color.Transparent
    }
    val activeLevel = maxOf(heat, vent)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0x1EFFFFFF),
        border = BorderStroke(
            1.2.dp,
            if (activeLevel > 0) activeGlowColor.copy(alpha = 0.75f) else Color(0x33FFFFFF)
        ),
        modifier = Modifier.width(248.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)

            Box(modifier = Modifier.size(98.dp), contentAlignment = Alignment.Center) {
                if (activeLevel > 0) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Thermal / Airflow Radial Glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(activeGlowColor.copy(alpha = 0.14f + activeLevel * 0.10f), Color.Transparent)
                            ),
                            radius = size.minDimension * 0.56f
                        )
                        // Animated-style Thermal / Cool Waves around Seat Back & Cushion
                        for (i in 0 until activeLevel) {
                            val offsetX = size.width * (0.48f + i * 0.11f)
                            val wavePath = Path().apply {
                                moveTo(offsetX, size.height * 0.58f)
                                cubicTo(
                                    offsetX - 8f, size.height * 0.46f,
                                    offsetX + 8f, size.height * 0.36f,
                                    offsetX, size.height * 0.24f
                                )
                            }
                            drawPath(
                                path = wavePath,
                                color = activeGlowColor.copy(alpha = 0.85f),
                                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                Image(
                    painter = painterResource(R.drawable.ic_eq7_seat_contour),
                    contentDescription = label,
                    modifier = Modifier.size(86.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SeatLevelButton(
                    modifier = Modifier.weight(1f),
                    title = if (isArabic) "تدفئة" else "Heat",
                    level = heat,
                    accent = Eq7Colors.AmberAccent,
                    onClick = onHeat
                )
                SeatLevelButton(
                    modifier = Modifier.weight(1f),
                    title = if (isArabic) "تبريد" else "Vent",
                    level = vent,
                    accent = Eq7Colors.CyanAccent,
                    onClick = onVent
                )
            }
        }
    }
}

@Composable
private fun SeatLevelButton(
    modifier: Modifier,
    title: String,
    level: Int,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (level > 0) accent.copy(alpha = 0.22f) else Color(0x18FFFFFF),
        border = BorderStroke(1.dp, if (level > 0) accent else Color(0x33FFFFFF)),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(title, color = if (level > 0) accent else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..3).forEach { bar ->
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (bar <= level) accent else Color(0x38FFFFFF))
                    )
                }
            }
        }
    }
}

@Composable
private fun TempStepperColumn(label: String, temp: Float, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 11.sp)
        IconButton(onClick = onPlus, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
        Text(String.format(Locale.US, "%.1f°", temp), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onMinus, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
    }
}

@Composable
private fun ControlCenterDropdown(state: CockpitState, strings: AppStrings, vm: CockpitViewModel) {
    val metrics = LocalCockpitMetrics.current
    DropdownGlassPanel(modifier = Modifier.fillMaxWidth(metrics.dropdownWidthFraction)) {
        Text(strings.controlCenter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                DriveMode.ECO to strings.eco,
                DriveMode.COMFORT to strings.comfort,
                DriveMode.SPORT to strings.sport
            ).forEach { (mode, label) ->
                val active = state.driveMode == mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) Eq7Colors.CyanAccent else Color(0x22FFFFFF),
                    modifier = Modifier.weight(1f).clickable { vm.setDriveMode(mode) }
                ) {
                    Text(
                        label,
                        color = if (active) Color(0xFF0C151C) else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 10.dp).wrapContentWidth(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ControlTile(Modifier.weight(1f), Icons.Rounded.FrontHand, strings.autoHold, state.autoHold) { vm.toggleAutoHold() }
            ControlTile(Modifier.weight(1f), Icons.Rounded.DirectionsCar, strings.esc, state.escEnabled) { vm.toggleEsc() }
            ControlTile(Modifier.weight(1f), Icons.Rounded.WaterDrop, strings.wipers, state.wipersAuto) { vm.toggleWipers() }
            ControlTile(Modifier.weight(1f), Icons.Rounded.CameraAlt, "360°", state.camera360Active) { vm.toggleCamera360() }
            ControlTile(Modifier.weight(1f), Icons.Rounded.LightMode, strings.ambientLight, state.ambientLightEnabled) { vm.toggleAmbientLight() }
            ControlTile(Modifier.weight(1f), Icons.Rounded.CleaningServices, strings.screenClean, false) { vm.setScreenCleaning(true) }
        }

        Spacer(Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${strings.brightness}: ${(state.brightness * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                Slider(value = state.brightness, onValueChange = { vm.setBrightness(it) }, valueRange = 0.1f..1f)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("${strings.volume}: ${(state.mediaVolume * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                Slider(value = state.mediaVolume, onValueChange = { vm.setVolume(it) }, valueRange = 0f..1f)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleChipButton(strings.wifi, state.wifiEnabled, Eq7Colors.CyanAccent) { vm.toggleWifi() }
                ToggleChipButton(strings.bluetooth, state.bluetoothEnabled, Eq7Colors.CyanAccent) { vm.toggleBluetooth() }
                ToggleChipButton(strings.steeringHeat, state.steeringHeat, Eq7Colors.AmberAccent) { vm.toggleSteeringHeat() }
            }
        }
    }
}

@Composable
private fun PhoneDialDropdown(state: CockpitState, strings: AppStrings, vm: CockpitViewModel) {
    val metrics = LocalCockpitMetrics.current
    DropdownGlassPanel(modifier = Modifier.fillMaxWidth(if (metrics.isUltraWide720) 0.84f else 0.78f), accent = Eq7Colors.EmeraldGreen) {
        Text(strings.phoneAndDial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(modifier = Modifier.weight(0.45f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.speedDial, color = Eq7Colors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                state.speedDials.forEach { contact ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x22FFFFFF),
                        modifier = Modifier.fillMaxWidth().clickable { vm.placeCall(contact.phone) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(CircleShape).background(Eq7Colors.EmeraldGreen.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) { Text(contact.initials, color = Eq7Colors.EmeraldGreen, fontWeight = FontWeight.Bold) }
                                Column {
                                    Text(contact.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(contact.phone, color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                            }
                            Icon(Icons.Rounded.Call, null, tint = Eq7Colors.EmeraldGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(0.55f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0x33000000), modifier = Modifier.fillMaxWidth().height(44.dp)) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(state.dialBuffer.ifBlank { "..." }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { vm.backspaceDial() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Backspace, null, tint = Color(0xFF94A3B8))
                        }
                    }
                }
                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#"))
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { key ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x22FFFFFF),
                                modifier = Modifier.weight(1f).height(48.dp).clickable { vm.appendDialChar(key) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(key, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = { vm.placeCall() },
                    colors = ButtonDefaults.buttonColors(containerColor = Eq7Colors.EmeraldGreen),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Call, null, tint = Color(0xFF0C151C))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.callNow, color = Color(0xFF0C151C), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VehicleAppsDropdown(state: CockpitState, strings: AppStrings, vm: CockpitViewModel) {
    val metrics = LocalCockpitMetrics.current
    DropdownGlassPanel(modifier = Modifier.fillMaxWidth(metrics.dropdownWidthFraction)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings.vehicleAndApps, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            val tier = vm.bridge.getActivePermissionTier()
            Text(if (strings.isArabic) tier.titleAr else tier.titleEn, color = Eq7Colors.CyanAccent, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(245.dp).height(metrics.tpmsBoxHeight), contentAlignment = Alignment.Center) {
                Image(painter = painterResource(R.drawable.car_topdown_tpms), contentDescription = "TPMS", modifier = Modifier.width(125.dp).fillMaxHeight())
                TpmsBadge(Modifier.align(Alignment.TopStart).padding(top = 28.dp), state.tireFL)
                TpmsBadge(Modifier.align(Alignment.TopEnd).padding(top = 28.dp), state.tireFR)
                TpmsBadge(Modifier.align(Alignment.BottomStart).padding(bottom = 28.dp), state.tireRL)
                TpmsBadge(Modifier.align(Alignment.BottomEnd).padding(bottom = 28.dp), state.tireRR)
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${state.batteryPercent}% • ${state.estimatedRangeKm} KM", color = Eq7Colors.CyanAccent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(strings.batteryRange, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RangeStandard.entries.forEach { std ->
                            ToggleChipButton(std.label, state.rangeStandard == std, Eq7Colors.CyanAccent) { vm.setRangeStandard(std) }
                        }
                    }
                }

                Column {
                    Text("${strings.chargeLimit}: ${state.chargeLimitPercent}%", color = Color.White, fontSize = 12.sp)
                    Slider(
                        value = state.chargeLimitPercent.toFloat(),
                        onValueChange = { vm.setChargeLimit(it.toInt()) },
                        valueRange = 50f..100f,
                        colors = SliderDefaults.colors(thumbColor = Eq7Colors.CyanAccent, activeTrackColor = Eq7Colors.CyanAccent)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ControlTile(Modifier.weight(1f), Icons.Rounded.Lock, strings.doorsLock, state.doorsLocked) { vm.toggleDoorsLock() }
                    ControlTile(Modifier.weight(1f), Icons.Rounded.DirectionsCarFilled, strings.trunk, state.trunkOpen) { vm.toggleTrunk() }
                    ControlTile(Modifier.weight(1f), Icons.Rounded.EvStation, strings.chargePort, state.chargePortOpen) { vm.toggleChargePort() }
                    ControlTile(Modifier.weight(1f), Icons.Rounded.FlipCameraAndroid, strings.mirrorsFold, state.mirrorsFolded) { vm.toggleMirrorsFold() }
                }

                OutlinedButton(
                    onClick = { vm.bridge.openOemVehicleSettings() },
                    border = BorderStroke(1.dp, Eq7Colors.CyanAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.SettingsApplications, null, tint = Eq7Colors.CyanAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.oemSettings, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TpmsBadge(modifier: Modifier, telemetry: TireTelemetry) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color(0xCC111C26),
        border = BorderStroke(1.dp, Eq7Colors.CyanAccent.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(String.format(Locale.US, "%.1f bar", telemetry.bar), color = Eq7Colors.CyanAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("${telemetry.tempC}°C", color = Color(0xFFCBD5E1), fontSize = 9.sp)
        }
    }
}

@Composable
private fun ToggleChipButton(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent else Color(0x22FFFFFF),
        border = BorderStroke(1.dp, if (active) accent else Color(0x33FFFFFF)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            label,
            color = if (active) Color(0xFF0C151C) else Color.White,
            fontSize = 11.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun ControlTile(modifier: Modifier, icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) Eq7Colors.CyanAccent.copy(alpha = 0.25f) else Color(0x1FFFFFFF),
        border = BorderStroke(1.dp, if (active) Eq7Colors.CyanAccent else Color(0x33FFFFFF)),
        modifier = modifier.height(74.dp).clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = if (active) Eq7Colors.CyanAccent else Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1)
        }
    }
}
