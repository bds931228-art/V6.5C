package com.chery.eq7.launcher.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chery.eq7.launcher.bridge.FileManagerRepository
import com.chery.eq7.launcher.bridge.InstalledAppItem
import com.chery.eq7.launcher.bridge.SystemBridge
import com.chery.eq7.launcher.model.*
import com.chery.eq7.launcher.ui.theme.CockpitLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CockpitViewModel(application: Application) : AndroidViewModel(application) {
    val bridge = SystemBridge(application)
    val fileRepo = FileManagerRepository()

    private val _state = MutableStateFlow(CockpitState())
    val state: StateFlow<CockpitState> = _state.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    init {
        refreshInstalledApps()
        autoDetectOfflineMbtiles()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = bridge.loadInstalledApps()
        }
    }

    private fun autoDetectOfflineMbtiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val found = bridge.scanForFirstMbtiles()
            if (found != null) {
                _state.update { it.copy(activeMbtilesPath = found.absolutePath) }
            }
        }
    }

    fun setLayout(layout: CockpitLayout) = _state.update { it.copy(layout = layout) }
    fun cycleLayout() = _state.update { s ->
        val values = CockpitLayout.entries
        val next = values[(values.indexOf(s.layout) + 1) % values.size]
        s.copy(layout = next)
    }
    fun toggleLanguage() = _state.update { it.copy(isArabic = !it.isArabic) }
    fun navigateTo(dest: MainDestination) = _state.update { it.copy(destination = dest, activeDropdown = ActiveDropdown.NONE) }
    fun toggleDropdown(dropdown: ActiveDropdown) = _state.update {
        it.copy(activeDropdown = if (it.activeDropdown == dropdown) ActiveDropdown.NONE else dropdown)
    }
    fun closeDropdown() = _state.update { it.copy(activeDropdown = ActiveDropdown.NONE, showAcSubSettings = false) }

    fun adjustDriverTemp(delta: Float) = _state.update { s ->
        val next = (s.driverTemp + delta).coerceIn(16.0f, 32.0f)
        val pass = if (s.acSync) next else s.passengerTemp
        bridge.dispatchVehicleCommand("HVAC_DRIVER_TEMP", next.toString())
        s.copy(driverTemp = next, passengerTemp = pass, acPower = true)
    }
    fun adjustPassengerTemp(delta: Float) = _state.update { s ->
        val next = (s.passengerTemp + delta).coerceIn(16.0f, 32.0f)
        bridge.dispatchVehicleCommand("HVAC_PASS_TEMP", next.toString())
        s.copy(passengerTemp = next, acSync = false, acPower = true)
    }
    fun setFanSpeed(speed: Int) {
        val clamped = speed.coerceIn(0, 7)
        bridge.dispatchVehicleCommand("HVAC_FAN", clamped.toString())
        _state.update { it.copy(fanSpeed = clamped, acPower = clamped > 0, acAuto = false) }
    }
    fun setAirflowMode(mode: AirflowMode) {
        bridge.dispatchVehicleCommand("HVAC_AIRFLOW", mode.name)
        _state.update { it.copy(airflowMode = mode, acPower = true) }
    }
    fun cycleAirflowMode() = _state.update { s ->
        val modes = AirflowMode.entries
        s.copy(airflowMode = modes[(modes.indexOf(s.airflowMode) + 1) % modes.size])
    }
    fun toggleAcPower() = _state.update { it.copy(acPower = !it.acPower) }
    fun toggleAcAuto() = _state.update { it.copy(acAuto = !it.acAuto, acPower = true) }
    fun toggleAcSync() = _state.update { it.copy(acSync = !it.acSync, passengerTemp = it.driverTemp) }
    fun toggleAcRecirc() = _state.update { it.copy(acRecirculate = !it.acRecirculate) }
    fun toggleFrontDefrost() = _state.update { it.copy(frontDefrost = !it.frontDefrost) }
    fun toggleRearDefrost() = _state.update { it.copy(rearDefrost = !it.rearDefrost) }
    fun toggleAqs() = _state.update { it.copy(aqsActive = !it.aqsActive) }
    fun toggleSteeringHeat() = _state.update { it.copy(steeringHeat = !it.steeringHeat) }
    fun cycleDriverSeatHeat() = _state.update { it.copy(driverSeatHeat = (it.driverSeatHeat + 1) % 4, driverSeatVent = 0) }
    fun cycleDriverSeatVent() = _state.update { it.copy(driverSeatVent = (it.driverSeatVent + 1) % 4, driverSeatHeat = 0) }
    fun cyclePassengerSeatHeat() = _state.update { it.copy(passengerSeatHeat = (it.passengerSeatHeat + 1) % 4, passengerSeatVent = 0) }
    fun cyclePassengerSeatVent() = _state.update { it.copy(passengerSeatVent = (it.passengerSeatVent + 1) % 4, passengerSeatHeat = 0) }
    fun setScentCartridge(idx: Int) = _state.update { it.copy(scentCartridge = idx, scentEnabled = true) }
    fun setScentLevel(level: Int) = _state.update { it.copy(scentLevel = level.coerceIn(0, 3), scentEnabled = level > 0) }
    fun toggleAcSubSettings(show: Boolean) = _state.update { it.copy(showAcSubSettings = show) }

    fun setDriveMode(mode: DriveMode) {
        bridge.dispatchVehicleCommand("DRIVE_MODE", mode.name)
        _state.update { it.copy(driveMode = mode) }
    }
    fun toggleAutoHold() = _state.update { it.copy(autoHold = !it.autoHold) }
    fun toggleEsc() = _state.update { it.copy(escEnabled = !it.escEnabled) }
    fun toggleWipers() = _state.update { it.copy(wipersAuto = !it.wipersAuto) }
    fun toggleAmbientLight() = _state.update { it.copy(ambientLightEnabled = !it.ambientLightEnabled) }
    fun toggleCamera360() = _state.update { it.copy(camera360Active = !it.camera360Active) }
    fun setScreenCleaning(active: Boolean) = _state.update { it.copy(isScreenCleaning = active, activeDropdown = ActiveDropdown.NONE) }
    fun setBrightness(value: Float) {
        val v = value.coerceIn(0.1f, 1.0f)
        bridge.setScreenBrightness(v)
        _state.update { it.copy(brightness = v) }
    }
    fun setVolume(value: Float) {
        val v = value.coerceIn(0f, 1.0f)
        bridge.setMediaVolume(v)
        _state.update { it.copy(mediaVolume = v) }
    }
    fun toggleWifi() = _state.update {
        val next = !it.wifiEnabled
        bridge.toggleWifi(next)
        it.copy(wifiEnabled = next)
    }
    fun toggleBluetooth() = _state.update { it.copy(bluetoothEnabled = !it.bluetoothEnabled) }
    fun toggleMusicPlay() = _state.update { it.copy(isMusicPlaying = !it.isMusicPlaying) }

    fun setRangeStandard(std: RangeStandard) = _state.update { it.copy(rangeStandard = std) }
    fun setChargeLimit(pct: Int) = _state.update { it.copy(chargeLimitPercent = pct.coerceIn(50, 100)) }
    fun toggleDoorsLock() = _state.update { it.copy(doorsLocked = !it.doorsLocked) }
    fun toggleTrunk() = _state.update { it.copy(trunkOpen = !it.trunkOpen) }
    fun toggleChargePort() = _state.update { it.copy(chargePortOpen = !it.chargePortOpen) }
    fun toggleMirrorsFold() = _state.update { it.copy(mirrorsFolded = !it.mirrorsFolded) }

    fun selectCity(cityId: String) = _state.update { it.copy(selectedCityId = cityId) }
    fun setShowAddCityDialog(show: Boolean) = _state.update { it.copy(showAddCityDialog = show) }
    fun addOnlineIraqCity(city: IraqCity) = _state.update { s ->
        if (s.cities.any { it.id == city.id }) s.copy(selectedCityId = city.id, showAddCityDialog = false)
        else s.copy(cities = s.cities + city, selectedCityId = city.id, showAddCityDialog = false)
    }
    fun setActiveMbtilesPath(path: String) = _state.update {
        it.copy(activeMbtilesPath = path, destination = MainDestination.HOME)
    }

    fun appendDialChar(ch: String) = _state.update { it.copy(dialBuffer = (it.dialBuffer + ch).take(16)) }
    fun backspaceDial() = _state.update { it.copy(dialBuffer = it.dialBuffer.dropLast(1)) }
    fun placeCall(number: String = _state.value.dialBuffer) {
        if (number.isNotBlank()) bridge.dialNumber(number)
    }
}
