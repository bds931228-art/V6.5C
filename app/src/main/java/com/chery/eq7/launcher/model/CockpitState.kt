package com.chery.eq7.launcher.model

import com.chery.eq7.launcher.ui.theme.CockpitLayout

enum class MainDestination { HOME, MY_APPS, FILE_MANAGER, STORE, UPDATES }
enum class ActiveDropdown { NONE, CLIMATE, CONTROL_CENTER, PHONE, VEHICLE }
enum class DriveMode { ECO, COMFORT, SPORT }
enum class AirflowMode { FACE, FACE_FEET, FEET, WINDSHIELD }
enum class RangeStandard(val label: String, val multiplier: Float) {
    CLTC("CLTC", 1.0f), NEDC("NEDC", 0.94f), WLTP("WLTP", 0.82f)
}

enum class BridgePermissionTier(val level: Int, val titleAr: String, val titleEn: String) {
    STANDARD(1, "المستوى 1: صلاحيات أندرويد القياسية", "Tier 1: Standard Android APIs"),
    OEM_BRIDGE(2, "المستوى 2: جسر النظام والسيارة (OEM)", "Tier 2: OEM Broadcast / CarProperty"),
    PRIVILEGED(3, "المستوى 3: تحكم متقدم (System/Shizuku)", "Tier 3: Privileged / System Bridge")
}

data class TireTelemetry(
    val bar: Float,
    val tempC: Int
)

data class IraqCity(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val lat: Double,
    val lng: Double,
    val isOfflineReady: Boolean,
    val sizeMb: Int
)

data class SpeedDialContact(
    val name: String,
    val phone: String,
    val initials: String
)

data class CockpitState(
    val layout: CockpitLayout = CockpitLayout.SPATIAL_GLASS,
    val isArabic: Boolean = true,
    val destination: MainDestination = MainDestination.HOME,
    val activeDropdown: ActiveDropdown = ActiveDropdown.NONE,
    val isScreenCleaning: Boolean = false,
    val acPower: Boolean = true,
    val driverTemp: Float = 21.5f,
    val passengerTemp: Float = 22.0f,
    val fanSpeed: Int = 3,
    val airflowMode: AirflowMode = AirflowMode.FACE,
    val acAuto: Boolean = true,
    val acSync: Boolean = true,
    val acRecirculate: Boolean = true,
    val frontDefrost: Boolean = false,
    val rearDefrost: Boolean = false,
    val aqsActive: Boolean = true,
    val pm25Value: Int = 14,
    val driverSeatHeat: Int = 1,
    val driverSeatVent: Int = 0,
    val passengerSeatHeat: Int = 0,
    val passengerSeatVent: Int = 0,
    val steeringHeat: Boolean = false,
    val scentEnabled: Boolean = true,
    val scentCartridge: Int = 1,
    val scentLevel: Int = 2,
    val showAcSubSettings: Boolean = false,
    val driveMode: DriveMode = DriveMode.COMFORT,
    val autoHold: Boolean = true,
    val escEnabled: Boolean = true,
    val wipersAuto: Boolean = true,
    val ambientLightEnabled: Boolean = true,
    val camera360Active: Boolean = false,
    val brightness: Float = 0.80f,
    val mediaVolume: Float = 0.65f,
    val wifiEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val isMusicPlaying: Boolean = true,
    val currentTrackTitle: String = "Chery eQ7 Drive Mix",
    val currentTrackArtist: String = "Bluetooth Audio",
    val batteryPercent: Int = 84,
    val baseCltcRangeKm: Int = 512,
    val rangeStandard: RangeStandard = RangeStandard.CLTC,
    val chargeLimitPercent: Int = 90,
    val doorsLocked: Boolean = true,
    val trunkOpen: Boolean = false,
    val chargePortOpen: Boolean = false,
    val mirrorsFolded: Boolean = false,
    val tireFL: TireTelemetry = TireTelemetry(2.4f, 31),
    val tireFR: TireTelemetry = TireTelemetry(2.4f, 32),
    val tireRL: TireTelemetry = TireTelemetry(2.5f, 30),
    val tireRR: TireTelemetry = TireTelemetry(2.5f, 31),
    val speedKmh: Int = 0,
    val gear: String = "P",
    val selectedCityId: String = "mosul",
    val cities: List<IraqCity> = listOf(
        IraqCity("mosul", "الموصل", "Mosul", 36.3489, 43.1577, true, 118),
        IraqCity("duhok", "دهوك", "Duhok", 36.8669, 42.9503, true, 64),
        IraqCity("erbil", "أربيل", "Erbil", 36.1911, 44.0092, true, 142)
    ),
    val activeMbtilesPath: String? = null,
    val showAddCityDialog: Boolean = false,
    val dialBuffer: String = "",
    val speedDials: List<SpeedDialContact> = listOf(
        SpeedDialContact("المنزل", "07701234567", "م"),
        SpeedDialContact("العمل", "07501234567", "ع"),
        SpeedDialContact("الطوارئ", "104", "ط"),
        SpeedDialContact("الصيانة eQ7", "07719998877", "ص")
    )
) {
    val estimatedRangeKm: Int
        get() = ((baseCltcRangeKm * (batteryPercent / 100f)) * rangeStandard.multiplier).toInt()
}
