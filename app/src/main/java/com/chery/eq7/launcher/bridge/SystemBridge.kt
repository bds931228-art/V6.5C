package com.chery.eq7.launcher.bridge

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import com.chery.eq7.launcher.model.BridgePermissionTier
import java.io.File

data class StorageStats(
    val label: String,
    val path: String,
    val usedGb: Float,
    val totalGb: Float,
    val isUsb: Boolean
) {
    val progress: Float get() = if (totalGb > 0f) (usedGb / totalGb).coerceIn(0f, 1f) else 0f
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val iconBitmap: ImageBitmap? = null
)

enum class AppCategory { ALL, NAVIGATION, AUDIO, ENTERTAINMENT, TOOLS, MAINTENANCE }

class SystemBridge(private val context: Context) {

    fun setMediaVolume(fraction: Float) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction.coerceIn(0f, 1f) * max).toInt(), 0)
        }
    }

    fun setScreenBrightness(fraction: Float): Boolean {
        return runCatching {
            if (Settings.System.canWrite(context)) {
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (fraction.coerceIn(0.05f, 1f) * 255).toInt())
                true
            } else false
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    fun toggleWifi(enabled: Boolean): Boolean {
        return runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            wm.isWifiEnabled = enabled
            true
        }.getOrDefault(false)
    }

    fun openSystemSettings(action: String = Settings.ACTION_SETTINGS) {
        runCatching {
            context.startActivity(Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    fun dialNumber(number: String) {
        if (number.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    fun launchApp(packageName: String): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else false
        }.getOrDefault(false)
    }

    fun installApk(apkFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openMediaFile(file: File, mimeType: String): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dispatchVehicleCommand(command: String, value: String): String {
        return runCatching {
            context.sendBroadcast(Intent("com.chery.vehicle.ACTION_CONTROL").apply {
                putExtra("command", command)
                putExtra("value", value)
            })
            "OEM Bridge [$command=$value]"
        }.getOrDefault("Standalone [$command=$value]")
    }

    fun openOemVehicleSettings() {
        val oemCandidates = listOf(
            "com.chery.carsettings",
            "com.desaysv.carsettings",
            "com.incall.apps.carsetting",
            "com.android.car.settings"
        )
        for (pkg in oemCandidates) {
            if (launchApp(pkg)) return
        }
        openSystemSettings(Settings.ACTION_SETTINGS)
    }

    fun getActivePermissionTier(): BridgePermissionTier {
        return if (Settings.System.canWrite(context)) BridgePermissionTier.OEM_BRIDGE else BridgePermissionTier.STANDARD
    }

    fun loadInstalledApps(): List<InstalledAppItem> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = runCatching { pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL) }.getOrDefault(emptyList())
        val apps = resolved
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm)?.toString() ?: pkg
                val iconBmp = runCatching { drawableToImageBitmap(info.loadIcon(pm), 128) }.getOrNull()
                InstalledAppItem(pkg, label, classifyPackage(pkg, label), iconBmp)
            }
            .sortedBy { it.label.lowercase() }
        return if (apps.isNotEmpty()) apps else fallbackDemoApps()
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val scaled = Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
            return scaled.asImageBitmap()
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp.asImageBitmap()
    }

    private fun classifyPackage(pkg: String, label: String): AppCategory {
        val key = "${pkg.lowercase()} ${label.lowercase()}"
        return when {
            listOf("map", "nav", "waze", "gps", "osmand", "sygic", "ملاح", "خريط").any { it in key } -> AppCategory.NAVIGATION
            listOf("music", "spotify", "radio", "audio", "anghami", "quran", "صوت", "موسيق").any { it in key } -> AppCategory.AUDIO
            listOf("youtube", "video", "vlc", "netflix", "tv", "media", "فيديو", "ترفي").any { it in key } -> AppCategory.ENTERTAINMENT
            listOf("obd", "car", "tpms", "diag", "torque", "chery", "صيان", "فحص").any { it in key } -> AppCategory.MAINTENANCE
            else -> AppCategory.TOOLS
        }
    }

    private fun fallbackDemoApps(): List<InstalledAppItem> = listOf(
        InstalledAppItem("com.google.android.apps.maps", "خرائط Google", AppCategory.NAVIGATION),
        InstalledAppItem("com.waze", "Waze", AppCategory.NAVIGATION),
        InstalledAppItem("com.spotify.music", "Spotify", AppCategory.AUDIO),
        InstalledAppItem("com.google.android.youtube", "YouTube", AppCategory.ENTERTAINMENT),
        InstalledAppItem("org.videolan.vlc", "VLC Player", AppCategory.ENTERTAINMENT),
        InstalledAppItem("com.chery.tpms", "ضغط الإطارات TPMS", AppCategory.MAINTENANCE),
        InstalledAppItem("com.chery.diag", "فحص وصيانة eQ7", AppCategory.MAINTENANCE),
        InstalledAppItem("com.android.settings", "الإعدادات", AppCategory.TOOLS)
    )

    fun getInternalStorageRoot(): File = Environment.getExternalStorageDirectory()

    fun getStorageStats(): Pair<StorageStats, StorageStats?> {
        val internalStats = computeStatFs("ذاكرة السيارة", getInternalStorageRoot(), isUsb = false)
        val usbStats = findUsbRoot()?.let { computeStatFs("USB", it, isUsb = true) }
        return internalStats to usbStats
    }

    fun findUsbRoot(): File? {
        for (base in listOf(File("/storage"), File("/mnt/media_rw"), File("/mnt/usb_storage"))) {
            val children = base.listFiles() ?: continue
            for (child in children) {
                val name = child.name.lowercase()
                if (child.isDirectory && child.canRead() && name != "emulated" && name != "self" && !name.startsWith(".")) {
                    return child
                }
            }
        }
        return null
    }

    fun scanForFirstMbtiles(): File? {
        val roots = listOfNotNull(findUsbRoot(), getInternalStorageRoot())
        val candidates = listOf("Maps", "IraqMaps", "Download", "")
        for (root in roots) {
            for (sub in candidates) {
                val dir = if (sub.isEmpty()) root else File(root, sub)
                val match = dir.listFiles()?.firstOrNull { it.isFile && it.name.endsWith(".mbtiles", ignoreCase = true) }
                if (match != null) return match
            }
        }
        return null
    }

    private fun computeStatFs(label: String, dir: File, isUsb: Boolean): StorageStats {
        return runCatching {
            val stat = StatFs(dir.absolutePath)
            val totalBytes = stat.blockCountLong * stat.blockSizeLong
            val availBytes = stat.availableBlocksLong * stat.blockSizeLong
            val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
            val gb = 1024f * 1024f * 1024f
            StorageStats(label, dir.absolutePath, usedBytes / gb, totalBytes / gb, isUsb)
        }.getOrDefault(
            StorageStats(label, dir.absolutePath, if (isUsb) 12.4f else 28.6f, 64f, isUsb)
        )
    }
}
