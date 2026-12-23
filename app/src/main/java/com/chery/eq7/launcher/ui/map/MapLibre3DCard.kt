package com.chery.eq7.launcher.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.chery.eq7.launcher.model.AppStrings
import com.chery.eq7.launcher.model.CockpitState
import com.chery.eq7.launcher.model.IraqCity
import com.chery.eq7.launcher.ui.components.GlassCard
import com.chery.eq7.launcher.ui.theme.CockpitPalette
import com.chery.eq7.launcher.ui.theme.Eq7Colors
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.io.File

private const val DARK_3D_STYLE_URL = "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json"
private const val LIGHT_3D_STYLE_URL = "https://basemaps.cartocdn.com/gl/positron-gl-style/style.json"

private fun buildLocalMbtilesStyleJson(mbtilesPath: String, isLight: Boolean): String {
    val bg = if (isLight) "#DDE7EF" else "#0E1B26"
    val road = if (isLight) "#3B82F6" else "#22D3EE"
    val escaped = mbtilesPath.replace("\\", "/")
    return """
        {
          "version": 8,
          "name": "CheryEQ7Offline",
          "sources": {
            "offline_tiles": {
              "type": "vector",
              "url": "mbtiles://$escaped"
            }
          },
          "layers": [
            { "id": "bg", "type": "background", "paint": { "background-color": "$bg" } },
            { "id": "roads", "type": "line", "source": "offline_tiles", "source-layer": "transportation", "paint": { "line-color": "$road", "line-width": 2.0 } }
          ]
        }
    """.trimIndent()
}

@Composable
fun MapLibre3DCard(
    modifier: Modifier = Modifier,
    state: CockpitState,
    palette: CockpitPalette,
    strings: AppStrings,
    onSelectCity: (String) -> Unit,
    onOpenAddCity: () -> Unit,
    onImportMbtiles: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activeCity = state.cities.firstOrNull { it.id == state.selectedCityId } ?: state.cities.first()
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }

    val mapView = remember {
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onStop(); mapView.onDestroy() }
        }
    }

    // Apply style whenever theme (light/dark) or .mbtiles path changes
    LaunchedEffect(mapLibreRef, palette.isLight, state.activeMbtilesPath) {
        val map = mapLibreRef ?: return@LaunchedEffect
        val mbtilesPath = state.activeMbtilesPath
        val builder = if (!mbtilesPath.isNullOrBlank() && File(mbtilesPath).exists()) {
            Style.Builder().fromJson(buildLocalMbtilesStyleJson(mbtilesPath, palette.isLight))
        } else {
            Style.Builder().fromUri(if (palette.isLight) LIGHT_3D_STYLE_URL else DARK_3D_STYLE_URL)
        }
        runCatching { map.setStyle(builder) }
    }

    // Smooth 3D tilted camera fly-to whenever the user switches city (Mosul / Duhok / Erbil / Online)
    LaunchedEffect(mapLibreRef, activeCity.id) {
        val map = mapLibreRef ?: return@LaunchedEffect
        val cam = CameraPosition.Builder()
            .target(LatLng(activeCity.lat, activeCity.lng))
            .zoom(13.2)
            .tilt(52.0)
            .bearing(15.0)
            .build()
        runCatching { map.animateCamera(CameraUpdateFactory.newCameraPosition(cam), 900) }
    }

    GlassCard(modifier = modifier, palette = palette, cornerRadius = 22.dp, accentHighlight = true) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = {
                    mapView.apply {
                        getMapAsync { map ->
                            mapLibreRef = map
                            map.uiSettings.apply {
                                isCompassEnabled = false
                                isLogoEnabled = false
                                isAttributionEnabled = false
                                isTiltGesturesEnabled = true
                                isRotateGesturesEnabled = true
                            }
                            val initialCam = CameraPosition.Builder()
                                .target(LatLng(activeCity.lat, activeCity.lng))
                                .zoom(13.2)
                                .tilt(52.0)
                                .bearing(15.0)
                                .build()
                            map.cameraPosition = initialCam
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Top HUD Overlay
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xD90C151C),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Navigation, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                            Column {
                                Text(if (strings.isArabic) activeCity.nameAr else activeCity.nameEn, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                val sub = state.activeMbtilesPath?.let { File(it).name } ?: "MapLibre 3D • ${activeCity.sizeMb} MB"
                                Text(sub, color = palette.accent, fontSize = 9.sp)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xD90C151C),
                        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                        modifier = Modifier.clickable { onImportMbtiles() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.FileUpload, null, tint = palette.accent, modifier = Modifier.size(13.dp))
                            Text(".mbtiles", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Bottom Iraq Offline Cities Bar
            LazyRow(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(state.cities) { city ->
                    val selected = city.id == state.selectedCityId
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) palette.accent else Color(0xD90C151C),
                        border = BorderStroke(1.dp, if (selected) palette.accent else Color(0x44FFFFFF)),
                        modifier = Modifier.clickable { onSelectCity(city.id) }
                    ) {
                        Text(
                            text = if (strings.isArabic) city.nameAr else city.nameEn,
                            color = if (selected) Color(0xFF0C151C) else Color.White,
                            fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xD91E303E),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                        modifier = Modifier.clickable { onOpenAddCity() }
                    ) {
                        Text(
                            text = strings.addCityOnline,
                            color = palette.accent,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddOnlineCityDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAddCity: (IraqCity) -> Unit
) {
    val onlineCatalog = listOf(
        IraqCity("baghdad", "بغداد", "Baghdad", 33.3152, 44.3661, false, 240),
        IraqCity("sulaymaniyah", "السليمانية", "Sulaymaniyah", 35.5650, 45.4329, false, 95),
        IraqCity("kirkuk", "كركوك", "Kirkuk", 35.4681, 44.3922, false, 78),
        IraqCity("basra", "البصرة", "Basra", 30.5085, 47.7804, false, 160),
        IraqCity("najaf", "النجف", "Najaf", 32.0000, 44.3360, false, 88)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1B2631),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFCBD5E1),
        title = { Text(strings.addCityOnline, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                onlineCatalog.forEach { city ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF243444),
                        border = BorderStroke(1.dp, Eq7Colors.CyanAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().clickable { onAddCity(city.copy(isOfflineReady = true)) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (strings.isArabic) city.nameAr else city.nameEn, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("${city.sizeMb} MB", color = Eq7Colors.CyanAccent, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.close, color = Eq7Colors.CyanAccent) }
        }
    )
}
