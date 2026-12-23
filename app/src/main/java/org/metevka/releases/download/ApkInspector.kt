package org.metevka.releases.download

import android.app.DownloadManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.FileOutputStream

/** Читает packageName/versionCode скачанного APK и сверяет его с установленным пакетом. */
internal class ApkInspector(context: Context, private val manager: DownloadManager) {

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    /**
     * PackageManager не читает APK из content://, поэтому файл копируется во временный кэш.
     * Возвращает packageName и versionCode.
     */
    fun inspect(downloadId: Long): Pair<String, Long>? {
        val dir = File(appContext.cacheDir, "apk_inspect")
        val tmp = runCatching {
            if (!dir.exists()) dir.mkdirs()
            File.createTempFile("inspect-", ".apk", dir)
        }.getOrNull() ?: return null
        return try {
            val pfd = runCatching { manager.openDownloadedFile(downloadId) }.getOrNull() ?: return null
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            }
            val info = packageManager.getPackageArchiveInfo(tmp.absolutePath, 0) ?: return null
            val name = info.packageName?.takeIf { it.isNotBlank() } ?: return null
            name to PackageInfoCompat.getLongVersionCode(info)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { tmp.delete() }
        }
    }

    fun isInstalledAtLeast(packageName: String?, apkVersionCode: Long?): Boolean {
        if (packageName.isNullOrBlank() || apkVersionCode == null) return false
        return try {
            val info = packageManager.getPackageInfo(packageName, 0)
            PackageInfoCompat.getLongVersionCode(info) >= apkVersionCode
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
