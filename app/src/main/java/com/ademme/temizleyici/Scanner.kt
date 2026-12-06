package com.ademme.temizleyici

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class FoundFile(val file: File, val size: Long, val important: Boolean = false)

data class UsageEntry(val label: String, val size: Long)

data class ScanResult(
    val largeFiles: List<FoundFile>,
    val duplicateGroups: List<List<FoundFile>>,
    val apks: List<FoundFile>,
    val junk: List<FoundFile>,
    val emptyDirs: List<File>,
    val byType: List<UsageEntry>,
    val byFolder: List<UsageEntry>,
    val fileCount: Int,
    val totalBytes: Long,
    val importantCount: Int,
) {
    val isEmpty: Boolean
        get() = largeFiles.isEmpty() && duplicateGroups.isEmpty() && apks.isEmpty() &&
            junk.isEmpty() && emptyDirs.isEmpty()
}

object Scanner {
    private const val LARGE_FILE_BYTES = 100L * 1024 * 1024
    private const val MIN_DUPLICATE_BYTES = 100L * 1024
    private const val MAX_DUPLICATE_HASH_BYTES = 300L * 1024 * 1024

    private val junkExtensions = setOf("tmp", "temp", "log", "bak", "old", "chk", "dmp")
    private val junkDirMarkers = listOf("/.thumbnails/", "/.cache/", "/cache/")

    // Android'in uygulamalara kapalı tuttuğu klasörler; taranmaz
    private fun isProtectedDir(file: File): Boolean {
        val p = file.path
        return p.contains("/Android/data") || p.contains("/Android/obb")
    }

    suspend fun scan(onProgress: (String) -> Unit): ScanResult = withContext(Dispatchers.IO) {
        val root = Environment.getExternalStorageDirectory()
        val rootPath = root.path
        val files = ArrayList<FoundFile>()
        val emptyDirs = ArrayList<File>()
        val typeSizes = HashMap<String, Long>()
        val folderSizes = HashMap<String, Long>()

        onProgress("Dosyalar listeleniyor…")
        var counter = 0
        root.walkTopDown()
            .onEnter { dir -> !isProtectedDir(dir) }
            .forEach { f ->
                if (f.isDirectory) {
                    if (!isProtectedDir(f) && f != root && f.list()?.isEmpty() == true) {
                        emptyDirs.add(f)
                    }
                } else if (f.isFile) {
                    val len = f.length()
                    files.add(FoundFile(f, len, Important.isImportant(f)))

                    val type = Important.typeOf(f)
                    typeSizes[type] = (typeSizes[type] ?: 0L) + len

                    val rel = f.path.removePrefix(rootPath).trimStart('/')
                    val folder = if (rel.contains('/')) rel.substringBefore('/') else "(Ana dizin)"
                    folderSizes[folder] = (folderSizes[folder] ?: 0L) + len

                    counter++
                    if (counter % 500 == 0) onProgress("$counter dosya tarandı…")
                }
            }

        // Her liste büyükten küçüğe sıralıdır
        val large = files.filter { it.size >= LARGE_FILE_BYTES }.sortedByDescending { it.size }
        val apks = files.filter { it.file.extension.equals("apk", true) }.sortedByDescending { it.size }
        val junk = files.filter { isJunk(it.file) }.sortedByDescending { it.size }

        onProgress("Kopya dosyalar aranıyor…")
        val duplicates = findDuplicates(files, onProgress)

        ScanResult(
            largeFiles = large,
            duplicateGroups = duplicates,
            apks = apks,
            junk = junk,
            emptyDirs = emptyDirs,
            byType = typeSizes.map { UsageEntry(it.key, it.value) }.sortedByDescending { it.size },
            byFolder = folderSizes.map { UsageEntry(it.key, it.value) }.sortedByDescending { it.size },
            fileCount = files.size,
            totalBytes = files.sumOf { it.size },
            importantCount = files.count { it.important },
        )
    }

    private fun isJunk(file: File): Boolean {
        val ext = file.extension.lowercase()
        if (ext in junkExtensions) return true
        if (file.name.startsWith("thumbdata")) return true
        val path = file.path.lowercase()
        return junkDirMarkers.any { path.contains(it) }
    }

    private fun findDuplicates(
        files: List<FoundFile>,
        onProgress: (String) -> Unit,
    ): List<List<FoundFile>> {
        val bySize = files
            .filter { it.size in MIN_DUPLICATE_BYTES..MAX_DUPLICATE_HASH_BYTES }
            .groupBy { it.size }
            .filter { it.value.size > 1 }

        val result = ArrayList<List<FoundFile>>()
        var done = 0
        for ((_, sameSize) in bySize) {
            val byHash = sameSize.groupBy { hash(it.file) }.filterKeys { it != null }
            for ((_, group) in byHash) {
                if (group.size > 1) result.add(group.sortedBy { it.file.lastModified() })
            }
            done++
            if (done % 20 == 0) onProgress("Kopya kontrolü: $done/${bySize.size}")
        }
        // En çok yer kaplayan (boşa giden) grup başta
        return result.sortedByDescending { it[0].size * (it.size - 1) }
    }

    private fun hash(file: File): String? = try {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        null
    }

    /**
     * Seçilen dosya/klasörleri siler ve silinen sayısını döndürür.
     * Önemli dosyalar (bkz. [Important]) burada da elenir: arayüz hatası olsa bile silinmez.
     */
    suspend fun delete(paths: List<File>): Int = withContext(Dispatchers.IO) {
        paths
            .filter { it.isDirectory || !Important.isImportant(it) }
            .count { it.delete() }
    }
}
