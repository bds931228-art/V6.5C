# Chery eQ7 Launcher v6.5.0 (Studio Edition)

Standalone Android 9+ (API 28) automotive cockpit launcher (`com.chery.eq7.launcher`, `versionCode = 65`, `versionName = 6.5.0`).

## Upgrades Included in v6.5.0
1. **High-Resolution Studio Assets (`res/drawable-nodpi/`):** Custom-rendered 1600×840 hero car visuals (`car_hero_eq7_dark.png`, `car_hero_eq7.png`, `car_hero_eq7_horizon.png`), 720×1120 top-down TPMS visual (`car_topdown_tpms.png`), and 512×512 metallic squircle launcher icon (`ic_eq7_launcher.png`).
2. **Real MapLibre 3D Vector Engine (`MapLibre3DCard.kt`):** Real `MapView` bound to Compose lifecycle with 52° 3D tilt camera, auto-detection & loading of local `.mbtiles` files, smooth city switching (Mosul, Duhok, Erbil), and online Iraqi city catalog.
3. **Real App Icons (`SystemBridge.kt`):** Extracts actual installed app icons via `PackageManager.loadIcon()` into `ImageBitmap` for the 4×3 glass grid in My Apps.
4. **Real File Manager (`FileManagerRepository.kt`):** Real browsing of Car Storage & USB Drive, Copy/Move/Paste, New Folder, Delete, Safe Eject USB, direct `.apk` installation via `FileProvider`, and one-tap `.mbtiles` loading into the 3D map.

## Building the APK
- **GitHub Actions:** Push to `main` and run **Build Chery eQ7 Launcher v6.5.0 APK** under Actions.
- **Android Studio:** Open folder with JDK 17 and choose **Build > Build APK(s)**.
