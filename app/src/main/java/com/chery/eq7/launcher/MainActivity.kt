package com.chery.eq7.launcher

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.chery.eq7.launcher.model.MainDestination
import com.chery.eq7.launcher.model.StringsProvider
import com.chery.eq7.launcher.ui.components.PersistentBottomDock
import com.chery.eq7.launcher.ui.components.TopStatusBar
import com.chery.eq7.launcher.ui.dropdowns.DropdownOverlayHost
import com.chery.eq7.launcher.ui.map.AddOnlineCityDialog
import com.chery.eq7.launcher.ui.screens.CockpitHomeScreen
import com.chery.eq7.launcher.ui.screens.UnifiedHubShell
import com.chery.eq7.launcher.ui.theme.Eq7Colors
import com.chery.eq7.launcher.ui.theme.Eq7Typography
import com.chery.eq7.launcher.ui.theme.LocalCockpitMetrics
import com.chery.eq7.launcher.ui.theme.computeCockpitMetrics
import com.chery.eq7.launcher.viewmodel.CockpitViewModel

class MainActivity : ComponentActivity() {
    private val vm: CockpitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveAutomotiveMode()
        setContent {
            MaterialTheme(typography = Eq7Typography) {
                CheryEq7LauncherRoot(vm)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveAutomotiveMode()
    }

    @Suppress("DEPRECATION")
    private fun enableImmersiveAutomotiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CheryEq7LauncherRoot(vm: CockpitViewModel) {
    val state by vm.state.collectAsState()
    val apps by vm.installedApps.collectAsState()
    val palette = Eq7Colors.paletteFor(state.layout)
    val strings = if (state.isArabic) StringsProvider.Arabic else StringsProvider.English
    val layoutDir = if (state.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backgroundBrush)
    ) {
        val metrics = computeCockpitMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val baseDensity = LocalDensity.current
        val driverDensity = Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * metrics.driverFontScale).coerceIn(1.0f, 1.32f)
        )

        CompositionLocalProvider(
            LocalLayoutDirection provides layoutDir,
            LocalCockpitMetrics provides metrics,
            LocalDensity provides driverDensity
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopStatusBar(
                    state = state,
                    palette = palette,
                    strings = strings,
                    onToggleDropdown = { vm.toggleDropdown(it) },
                    onCycleLayout = { vm.cycleLayout() },
                    onToggleLanguage = { vm.toggleLanguage() }
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (state.destination == MainDestination.HOME) {
                        CockpitHomeScreen(
                            state = state,
                            palette = palette,
                            strings = strings,
                            onToggleDropdown = { vm.toggleDropdown(it) },
                            onToggleMusicPlay = { vm.toggleMusicPlay() },
                            onSelectCity = { vm.selectCity(it) },
                            onOpenAddCity = { vm.setShowAddCityDialog(true) },
                            onImportMbtiles = { vm.navigateTo(MainDestination.FILE_MANAGER) }
                        )
                    } else {
                        UnifiedHubShell(
                            state = state,
                            apps = apps,
                            palette = palette,
                            strings = strings,
                            vm = vm
                        )
                    }
                }

                PersistentBottomDock(
                    state = state,
                    palette = palette,
                    strings = strings,
                    onHomeClick = { vm.navigateTo(MainDestination.HOME) },
                    onAppsClick = { vm.navigateTo(MainDestination.MY_APPS) },
                    onFilesClick = { vm.navigateTo(MainDestination.FILE_MANAGER) },
                    onToggleDropdown = { vm.toggleDropdown(it) },
                    onDriverTempDelta = { vm.adjustDriverTemp(it) },
                    onToggleFrontDefrost = { vm.toggleFrontDefrost() }
                )
            }

            DropdownOverlayHost(state = state, strings = strings, vm = vm)

            if (state.showAddCityDialog) {
                AddOnlineCityDialog(
                    strings = strings,
                    onDismiss = { vm.setShowAddCityDialog(false) },
                    onAddCity = { vm.addOnlineIraqCity(it) }
                )
            }

            if (state.isScreenCleaning) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { vm.setScreenCleaning(false) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.screenCleanHint,
                        color = Color(0x66FFFFFF),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
    }
