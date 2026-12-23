package com.chery.eq7.launcher.bridge

import java.io.File

enum class FileFilterType { ALL, USB, MUSIC, VIDEO, APK, MAPS }
enum class ClipboardOp { NONE, COPY, MOVE }

data class FileEntry(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val extension: String
)

class FileManagerRepository {

    fun listDirectory(dir: File, filter: FileFilterType): List<FileEntry> {
        val children = runCatching { dir.listFiles()?.toList() ?: emptyList() }.getOrDefault(emptyList())
        return children
            .filter { !it.name.startsWith(".") }
            .map { f ->
                FileEntry(
                    file = f,
                    name = f.name,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isFile) f.length() else 0L,
                    extension = f.extension.lowercase()
                )
            }
            .filter { entry ->
                if (entry.isDirectory) true
                else when (filter) {
                    FileFilterType.ALL, FileFilterType.USB -> true
                    FileFilterType.MUSIC -> entry.extension in setOf("mp3", "flac", "wav", "aac", "ogg", "m4a")
                    FileFilterType.VIDEO -> entry.extension in setOf("mp4", "mkv", "avi", "mov", "webm")
                    FileFilterType.APK -> entry.extension == "apk"
                    FileFilterType.MAPS -> entry.extension in setOf("mbtiles", "pmtiles", "geojson")
                }
            }
            .sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun createFolder(parent: File, folderName: String): Result<File> = runCatching {
        val target = File(parent, folderName.trim())
        if (!target.exists() && !target.mkdirs()) {
            error("تعذر إنشاء المجلد (تأكد من صلاحية التخزين)")
        }
        target
    }

    fun deleteEntry(file: File): Result<Unit> = runCatching {
        val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
        if (!ok) error("تعذر حذف ${file.name}")
    }

    fun copyOrMove(source: File, destDir: File, op: ClipboardOp): Result<File> = runCatching {
        val target = uniqueDestination(destDir, source.name)
        when (op) {
            ClipboardOp.COPY -> {
                if (source.isDirectory) source.copyRecursively(target, overwrite = false)
                else source.copyTo(target, overwrite = false)
            }
            ClipboardOp.MOVE -> {
                if (!source.renameTo(target)) {
                    if (source.isDirectory) source.copyRecursively(target, overwrite = false)
                    else source.copyTo(target, overwrite = false)
                    if (source.isDirectory) source.deleteRecursively() else source.delete()
                }
            }
            ClipboardOp.NONE -> error("لا توجد عملية محددة")
        }
        target
    }

    private fun uniqueDestination(destDir: File, originalName: String): File {
        var candidate = File(destDir, originalName)
        if (!candidate.exists()) return candidate
        val dot = originalName.lastIndexOf('.')
        val base = if (dot > 0) originalName.substring(0, dot) else originalName
        val ext = if (dot > 0) originalName.substring(dot) else ""
        var idx = 1
        while (candidate.exists()) {
            candidate = File(destDir, "${base}_$idx$ext")
            idx++
        }
        return candidate
    }
}
