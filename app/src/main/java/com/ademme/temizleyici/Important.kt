package com.ademme.temizleyici

import java.io.File

/**
 * Önemli dosya koruması. Buradan "önemli" çıkan dosyalar arayüzde kırmızı gösterilir,
 * seçilemez ve silme fonksiyonu tarafından da asla silinmez.
 */
object Important {
    private val documentExt = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf", "epub",
    )
    private val secretExt = setOf(
        "vcf", "jks", "keystore", "p12", "pfx", "pem", "key", "kdbx", "gpg", "asc",
        "crypt12", "crypt14", "crypt15",
    )
    private val photoExt = setOf("jpg", "jpeg", "heic", "heif", "dng")

    // Kişisel içerik klasörleri
    private val personalDirs = listOf("/dcim/", "/pictures/", "/movies/", "/documents/", "/recordings/", "/music/")
    private val ignoredDirs = listOf("/.thumbnails/", "/.cache/", "/cache/")

    fun isImportant(file: File): Boolean {
        val ext = file.extension.lowercase()
        if (ext in documentExt || ext in secretExt || ext in photoExt) return true
        val path = file.path.lowercase() + if (file.isDirectory) "/" else ""
        if (ignoredDirs.any { path.contains(it) }) return false
        return personalDirs.any { path.contains(it) }
    }

    // Depolama dökümü için dosya türü
    private val videoExt = setOf("mp4", "mkv", "mov", "3gp", "avi", "webm")
    private val audioExt = setOf("mp3", "m4a", "wav", "aac", "amr", "opus", "flac", "ogg")
    private val imageExt = photoExt + setOf("png", "webp", "gif", "bmp")
    private val archiveExt = setOf("zip", "rar", "7z", "tar", "gz")
    private val appExt = setOf("apk", "xapk", "apks")

    fun typeOf(file: File): String {
        val ext = file.extension.lowercase()
        return when {
            ext in videoExt -> "Videolar"
            ext in imageExt -> "Fotoğraflar"
            ext in audioExt -> "Ses"
            ext in documentExt || ext == "txt" -> "Belgeler"
            ext in appExt -> "Uygulama paketleri"
            ext in archiveExt -> "Arşivler"
            else -> "Diğer"
        }
    }
}
