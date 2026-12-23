package com.chery.eq7.launcher.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chery.eq7.launcher.R
import com.chery.eq7.launcher.bridge.*
import com.chery.eq7.launcher.model.AppStrings
import com.chery.eq7.launcher.model.CockpitState
import com.chery.eq7.launcher.model.MainDestination
import com.chery.eq7.launcher.ui.components.GlassCard
import com.chery.eq7.launcher.ui.theme.CockpitPalette
import com.chery.eq7.launcher.ui.theme.Eq7Colors
import com.chery.eq7.launcher.viewmodel.CockpitViewModel
import java.io.File
import java.util.Locale

@Composable
fun UnifiedHubShell(
    state: CockpitState,
    apps: List<InstalledAppItem>,
    palette: CockpitPalette,
    strings: AppStrings,
    vm: CockpitViewModel
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard(modifier = Modifier.width(175.dp).fillMaxHeight(), palette = palette, cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_eq7_launcher),
                    contentDescription = "eQ7",
                    modifier = Modifier.size(62.dp).clip(RoundedCornerShape(16.dp)).clickable { vm.navigateTo(MainDestination.HOME) }
                )
                Text("CHERY eQ7", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 4.dp))

                SidebarNavItem(Icons.Rounded.Apps, strings.myApps, state.destination == MainDestination.MY_APPS, palette) {
                    vm.navigateTo(MainDestination.MY_APPS)
                }
                SidebarNavItem(Icons.Rounded.FolderOpen, strings.fileManager, state.destination == MainDestination.FILE_MANAGER, palette) {
                    vm.navigateTo(MainDestination.FILE_MANAGER)
                }
                SidebarNavItem(Icons.Rounded.Storefront, strings.store, state.destination == MainDestination.STORE, palette) {
                    vm.navigateTo(MainDestination.STORE)
                }
                SidebarNavItem(Icons.Rounded.SystemUpdate, strings.updates, state.destination == MainDestination.UPDATES, palette) {
                    vm.navigateTo(MainDestination.UPDATES)
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            when (state.destination) {
                MainDestination.MY_APPS -> MyAppsContent(apps, palette, strings, vm)
                MainDestination.FILE_MANAGER -> FileManagerContent(palette, strings, vm)
                MainDestination.STORE -> InfoPlaceholderPane(Icons.Rounded.Storefront, strings.store, "متجر تطبيقات السيارة (APK & Maps Hub)", palette)
                MainDestination.UPDATES -> InfoPlaceholderPane(Icons.Rounded.SystemUpdate, strings.updates, "Chery eQ7 Launcher v6.5.0 (Build 65) — محدّث", palette)
                MainDestination.HOME -> Unit
            }
        }
    }
}

@Composable
private fun SidebarNavItem(icon: ImageVector, label: String, active: Boolean, palette: CockpitPalette, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) palette.accentSoft else Color.Transparent,
        border = BorderStroke(1.dp, if (active) palette.accent else Color.Transparent),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = if (active) palette.accent else palette.textSecondary, modifier = Modifier.size(20.dp))
            Text(label, color = if (active) palette.textPrimary else palette.textSecondary, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MyAppsContent(
    apps: List<InstalledAppItem>,
    palette: CockpitPalette,
    strings: AppStrings,
    vm: CockpitViewModel
) {
    var selectedCat by remember { mutableStateOf(AppCategory.ALL) }
    val filtered = remember(apps, selectedCat) {
        if (selectedCat == AppCategory.ALL) apps else apps.filter { it.category == selectedCat }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tabs = listOf(
                Triple(AppCategory.ALL, Icons.Rounded.GridView, strings.all),
                Triple(AppCategory.NAVIGATION, Icons.Rounded.Navigation, strings.navigation),
                Triple(AppCategory.AUDIO, Icons.Rounded.MusicNote, strings.audio),
                Triple(AppCategory.ENTERTAINMENT, Icons.Rounded.OndemandVideo, strings.entertainment),
                Triple(AppCategory.TOOLS, Icons.Rounded.Build, strings.tools),
                Triple(AppCategory.MAINTENANCE, Icons.Rounded.CarRepair, strings.diagnosticsMaintenance)
            )
            tabs.forEach { (cat, icon, label) ->
                val active = selectedCat == cat
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) palette.accentSoft else palette.cardSurface,
                    border = BorderStroke(1.2.dp, if (active) palette.accent else palette.cardBorder),
                    modifier = Modifier.clickable { selectedCat = cat }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, null, tint = if (active) palette.accent else palette.textSecondary, modifier = Modifier.size(16.dp))
                        Text(label, color = palette.textPrimary, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                GlassCard(
                    modifier = Modifier.height(108.dp).clickable { vm.bridge.launchApp(app.packageName) },
                    palette = palette,
                    cornerRadius = 18.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (app.iconBitmap != null) {
                            Image(
                                bitmap = app.iconBitmap,
                                contentDescription = app.label,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(palette.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (app.category) {
                                        AppCategory.NAVIGATION -> Icons.Rounded.Map
                                        AppCategory.AUDIO -> Icons.Rounded.Headphones
                                        AppCategory.ENTERTAINMENT -> Icons.Rounded.PlayCircle
                                        AppCategory.MAINTENANCE -> Icons.Rounded.CarRepair
                                        else -> Icons.Rounded.Android
                                    },
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(app.label, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun FileManagerContent(palette: CockpitPalette, strings: AppStrings, vm: CockpitViewModel) {
    val (carStats, usbStats) = remember { vm.bridge.getStorageStats() }
    val internalRoot = remember { vm.bridge.getInternalStorageRoot() }
    val usbRoot = remember { vm.bridge.findUsbRoot() }

    var currentDir by remember { mutableStateOf<File?>(null) } // null = Quick Colored Folders Home
    var activeFilter by remember { mutableStateOf(FileFilterType.ALL) }
    var selectedEntry by remember { mutableStateOf<FileEntry?>(null) }
    var clipboardFile by remember { mutableStateOf<File?>(null) }
    var clipboardOp by remember { mutableStateOf(ClipboardOp.NONE) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("") }

    val entries = remember(currentDir, activeFilter, refreshTick) {
        currentDir?.let { vm.fileRepo.listDirectory(it, activeFilter) } ?: emptyList()
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Storage Indicators Row (Clickable to browse real Car Storage or USB)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StorageProgressCard(
                modifier = Modifier.weight(1f).clickable {
                    currentDir = internalRoot; selectedEntry = null; statusMsg = internalRoot.absolutePath
                },
                title = strings.carStorage, used = carStats.usedGb, total = carStats.totalGb,
                progress = carStats.progress, icon = Icons.Rounded.Storage, accent = palette.accent, palette = palette
            )
            StorageProgressCard(
                modifier = Modifier.weight(1f).clickable {
                    if (usbRoot != null) {
                        currentDir = usbRoot; selectedEntry = null; statusMsg = usbRoot.absolutePath
                    } else {
                        statusMsg = "لم يتم اكتشاف فلاشة USB متصلة"
                    }
                },
                title = if (usbStats != null) strings.usbStorage else "${strings.usbStorage} (غير متصل)",
                used = usbStats?.usedGb ?: 0f, total = usbStats?.totalGb ?: 64f,
                progress = usbStats?.progress ?: 0f, icon = Icons.Rounded.Usb, accent = Eq7Colors.EmeraldGreen, palette = palette
            )
        }

        // Filter Chips + Breadcrumb Back Button
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (currentDir != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent),
                    modifier = Modifier.clickable {
                        val parent = currentDir?.parentFile
                        currentDir = if (parent != null && parent.canRead() && currentDir != internalRoot && currentDir != usbRoot) parent else null
                        selectedEntry = null
                    }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.ArrowBack, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Text(strings.backUp, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val filters = listOf(
                Triple(FileFilterType.ALL, Icons.Rounded.FolderCopy, strings.all),
                Triple(FileFilterType.USB, Icons.Rounded.Usb, "USB"),
                Triple(FileFilterType.MUSIC, Icons.Rounded.LibraryMusic, strings.music),
                Triple(FileFilterType.VIDEO, Icons.Rounded.Movie, strings.video),
                Triple(FileFilterType.APK, Icons.Rounded.Android, strings.apkApps),
                Triple(FileFilterType.MAPS, Icons.Rounded.Map, strings.iraqMaps)
            )
            filters.forEach { (f, icon, label) ->
                val active = activeFilter == f
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) palette.accentSoft else palette.cardSurface,
                    border = BorderStroke(1.2.dp, if (active) palette.accent else palette.cardBorder),
                    modifier = Modifier.clickable {
                        activeFilter = f
                        if (f == FileFilterType.USB) {
                            if (usbRoot != null) currentDir = usbRoot else statusMsg = "لا توجد فلاشة USB متصلة"
                        } else if (currentDir == null) {
                            currentDir = internalRoot
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(icon, null, tint = if (active) palette.accent else palette.textSecondary, modifier = Modifier.size(15.dp))
                        Text(label, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Main Area: Either Quick Colored Folders (Home) OR Real Directory Listing
        if (currentDir == null) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColoredFolderCard(Modifier.weight(1f), strings.music, "MP3 / FLAC", Icons.Rounded.MusicNote, Color(0xFF38BDF8), palette) {
                    activeFilter = FileFilterType.MUSIC
                    currentDir = File(internalRoot, "Music").takeIf { it.exists() } ?: internalRoot
                }
                ColoredFolderCard(Modifier.weight(1f), strings.iraqMaps, ".mbtiles (الموصل/دهوك/أربيل)", Icons.Rounded.Map, Color(0xFF10B981), palette) {
                    activeFilter = FileFilterType.MAPS
                    currentDir = File(internalRoot, "Download").takeIf { it.exists() } ?: internalRoot
                }
                ColoredFolderCard(Modifier.weight(1f), strings.apkApps, "مثبّت التطبيقات APK", Icons.Rounded.Android, Color(0xFFF59E0B), palette) {
                    activeFilter = FileFilterType.APK
                    currentDir = File(internalRoot, "Download").takeIf { it.exists() } ?: internalRoot
                }
                ColoredFolderCard(Modifier.weight(1f), strings.dashcam, "MP4 / تسجيلات الكاميرا", Icons.Rounded.Videocam, Color(0xFFF43F5E), palette) {
                    activeFilter = FileFilterType.VIDEO
                    currentDir = File(internalRoot, "Movies").takeIf { it.exists() } ?: internalRoot
                }
            }
        } else {
            GlassCard(modifier = Modifier.weight(1f).fillMaxWidth(), palette = palette, cornerRadius = 18.dp) {
                if (entries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("${strings.emptyFolder} (${currentDir?.name})", color = palette.textSecondary, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(entries, key = { it.file.absolutePath }) { item ->
                            val isSelected = selectedEntry?.file?.absolutePath == item.file.absolutePath
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) palette.accentSoft else Color(0x14FFFFFF),
                                border = BorderStroke(1.dp, if (isSelected) palette.accent else Color.Transparent),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (item.isDirectory) {
                                        currentDir = item.file; selectedEntry = null
                                    } else if (isSelected) {
                                        when (item.extension) {
                                            "apk" -> { vm.bridge.installApk(item.file); statusMsg = "بدء تثبيت ${item.name}" }
                                            "mbtiles" -> { vm.setActiveMbtilesPath(item.file.absolutePath); statusMsg = "تم تحميل الخريطة ${item.name}" }
                                            "mp3", "flac", "wav" -> vm.bridge.openMediaFile(item.file, "audio/*")
                                            "mp4", "mkv", "avi" -> vm.bridge.openMediaFile(item.file, "video/*")
                                            else -> statusMsg = item.file.absolutePath
                                        }
                                    } else {
                                        selectedEntry = item
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = when {
                                                item.isDirectory -> Icons.Rounded.Folder
                                                item.extension == "apk" -> Icons.Rounded.Android
                                                item.extension == "mbtiles" -> Icons.Rounded.Map
                                                item.extension in setOf("mp3", "flac", "wav") -> Icons.Rounded.MusicNote
                                                item.extension in setOf("mp4", "mkv") -> Icons.Rounded.Movie
                                                else -> Icons.Rounded.InsertDriveFile
                                            },
                                            contentDescription = null,
                                            tint = if (item.isDirectory) Eq7Colors.AmberAccent else palette.accent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(item.name, color = palette.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    val meta = if (item.isDirectory) "مجلد" else String.format(Locale.US, "%.1f MB", item.sizeBytes / (1024f * 1024f))
                                    Text(meta, color = palette.textSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (statusMsg.isNotEmpty()) {
            Text(statusMsg, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        // Real File Operations Bar (Copy / Move / Paste / New Folder / Delete / Safe Eject USB)
        GlassCard(modifier = Modifier.fillMaxWidth().height(50.dp), palette = palette, cornerRadius = 14.dp) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FileOpButton(Icons.Rounded.ContentCopy, strings.copy, palette.accent, palette.textPrimary) {
                    selectedEntry?.let {
                        clipboardFile = it.file; clipboardOp = ClipboardOp.COPY
                        statusMsg = "تم نسخ: ${it.name}"
                    } ?: run { statusMsg = "حدد ملفاً أولاً للنسخ" }
                }
                FileOpButton(Icons.Rounded.DriveFileMove, strings.move, palette.accent, palette.textPrimary) {
                    selectedEntry?.let {
                        clipboardFile = it.file; clipboardOp = ClipboardOp.MOVE
                        statusMsg = "جاهز لنقل: ${it.name}"
                    } ?: run { statusMsg = "حدد ملفاً أولاً للنقل" }
                }
                if (clipboardFile != null && currentDir != null) {
                    FileOpButton(Icons.Rounded.ContentPaste, strings.paste, Eq7Colors.EmeraldGreen, palette.textPrimary) {
                        val res = vm.fileRepo.copyOrMove(clipboardFile!!, currentDir!!, clipboardOp)
                        statusMsg = res.fold({ "تم اللصق بنجاح: ${it.name}" }, { it.message ?: "فشلت العملية" })
                        clipboardFile = null; clipboardOp = ClipboardOp.NONE; refreshTick++
                    }
                }
                FileOpButton(Icons.Rounded.CreateNewFolder, strings.newFolder, palette.accent, palette.textPrimary) {
                    if (currentDir == null) currentDir = internalRoot
                    showNewFolderDialog = true
                }
                FileOpButton(Icons.Rounded.DeleteOutline, strings.delete, Eq7Colors.DangerRed, palette.textPrimary) {
                    selectedEntry?.let { entry ->
                        val res = vm.fileRepo.deleteEntry(entry.file)
                        statusMsg = res.fold({ "تم حذف ${entry.name}" }, { it.message ?: "تعذر الحذف" })
                        selectedEntry = null; refreshTick++
                    } ?: run { statusMsg = "حدد ملفاً أو مجلداً للحذف" }
                }
                FileOpButton(Icons.Rounded.Eject, strings.safeEjectUsb, palette.accent, palette.textPrimary) {
                    vm.bridge.openSystemSettings(android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = Color(0xFF1B2631),
            titleContentColor = Color.White,
            title = { Text(strings.newFolder) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parent = currentDir ?: internalRoot
                    if (newFolderName.isNotBlank()) {
                        val res = vm.fileRepo.createFolder(parent, newFolderName)
                        statusMsg = res.fold({ "تم إنشاء المجلد: ${it.name}" }, { it.message ?: "تعذر الإنشاء" })
                        refreshTick++
                    }
                    newFolderName = ""; showNewFolderDialog = false
                }) { Text("OK", color = Eq7Colors.CyanAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text(strings.close, color = Color.LightGray) }
            }
        )
    }
}

@Composable
private fun FileOpButton(icon: ImageVector, label: String, iconTint: Color, textColor: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(17.dp))
        Text(label, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StorageProgressCard(
    modifier: Modifier,
    title: String,
    used: Float,
    total: Float,
    progress: Float,
    icon: ImageVector,
    accent: Color,
    palette: CockpitPalette
) {
    GlassCard(modifier = modifier.height(72.dp), palette = palette, cornerRadius = 16.dp) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Text(String.format(Locale.US, "%.1f / %.0f GB", used, total), color = palette.textSecondary, fontSize = 11.sp)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = palette.cardBorder
            )
        }
    }
}

@Composable
private fun ColoredFolderCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    palette: CockpitPalette,
    onClick: () -> Unit
) {
    GlassCard(modifier = modifier.fillMaxHeight().clickable { onClick() }, palette = palette, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
            }
            Column {
                Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = palette.textSecondary, fontSize = 11.sp, maxLines = 2)
            }
        }
    }
}

@Composable
private fun InfoPlaceholderPane(icon: ImageVector, title: String, subtitle: String, palette: CockpitPalette) {
    GlassCard(modifier = Modifier.fillMaxSize(), palette = palette, cornerRadius = 22.dp) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = palette.accent, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = palette.textSecondary, fontSize = 13.sp)
        }
    }
}
