package org.metevka.releases.download

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.net.URL
import java.net.URLConnection

/**
 * Скачивание ассетов публичных релизов (и APK обновления приложения) через системный DownloadManager.
 * Файлы попадают в «Загрузки/MetevkaReleases/<репозиторий>/<тег>/<файл>».
 * Никаких токенов и заголовков авторизации: только публичные HTTPS-ссылки GitHub.
 */
object Downloader {

    private const val ROOT_FOLDER = "MetevkaReleases"

    fun isAllowedUrl(url: String): Boolean {
        val parsed = runCatching { URL(url) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host.lowercase()
        return host == "github.com" ||
            host == "api.github.com" ||
            host == "objects.githubusercontent.com" ||
            host == "release-assets.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    fun sanitizeFileName(fileName: String): String {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = buildString {
            for (ch in base) {
                if (ch.code < 32 || ch.code == 127 || ch in "\\/:*?\"<>|") append('_') else append(ch)
            }
        }.trim().trim('.').take(120)
        return cleaned.ifBlank { "release-asset" }
    }

    fun sanitizeFolder(folder: String?): String {
        val segments = folder.orEmpty()
            .split('/')
            .filter { it.isNotBlank() }
            .take(2)
            .map { sanitizeSegment(it, "repo") }
        return segments.joinToString("/").ifBlank { "releases" }
    }

    private fun sanitizeSegment(input: String, fallback: String): String {
        val cleaned = buildString {
            for (ch in input.trim()) {
                when {
                    ch.isLetterOrDigit() || ch == '.' || ch == '_' || ch == '-' -> append(ch)
                    ch.isWhitespace() -> append('_')
                }
            }
        }.trim('.', '_', '-').take(60)
        return cleaned.ifBlank { fallback }
    }

    @Throws(Exception::class)
    fun enqueue(
        context: Context,
        url: String,
        fileName: String,
        folder: String?,
    ): Long {
        require(isAllowedUrl(url)) { "URL is not allowed" }

        val safeFolder = sanitizeFolder(folder)
        val safeName = sanitizeFileName(fileName)
        val destination = "$ROOT_FOLDER/$safeFolder/$safeName"

        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(safeName)
            .setDescription("$ROOT_FOLDER/$safeFolder")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, destination)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        request.setMimeType(mimeTypeFor(safeName))

        val manager = context.applicationContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request)
    }

    /** MIME для запроса и для открытия файла в приложении по умолчанию (установщик для APK и т. п.). */
    fun mimeTypeFor(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".apk") -> "application/vnd.android.package-archive"
            lower.endsWith(".zip") -> "application/zip"
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> "application/gzip"
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") -> "application/x-xz"
            lower.endsWith(".exe") -> "application/vnd.microsoft.portable-executable"
            lower.endsWith(".dmg") -> "application/x-apple-diskimage"
            lower.endsWith(".aab") -> "application/octet-stream"
            else -> URLConnection.guessContentTypeFromName(fileName) ?: "application/octet-stream"
        }
    }
}
