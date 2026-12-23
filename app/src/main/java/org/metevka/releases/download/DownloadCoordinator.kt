package org.metevka.releases.download

import android.Manifest
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.metevka.releases.SettingsStore
import org.metevka.releases.data.AppUpdate
import org.metevka.releases.ui.stringsFor

/** Скачивание, открытие файлов и установка обновлений. Общий путь для ленты и настроек. */
class DownloadCoordinator(
    private val activity: ComponentActivity,
    private val downloads: DownloadStore,
    private val settings: SettingsStore,
) {
    private var pending: PendingDownload? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (id != -1L) {
                activity.lifecycleScope.launch(Dispatchers.IO) { downloads.onDownloadComplete(id) }
            }
        }
    }

    private val permissionLauncher =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onPermissionResult(granted)
        }

    fun register() {
        ContextCompat.registerReceiver(
            activity,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    fun unregister() {
        runCatching { activity.unregisterReceiver(receiver) }
    }

    fun onDownloadFailed() {
        val message = stringsFor(settings.uiLanguage).downloadFailedRetry
        activity.runOnUiThread { Toast.makeText(activity, message, Toast.LENGTH_LONG).show() }
    }

    /** Вызывается из JS-моста (фоновая нить). Возвращает JSON-ответ для страницы. */
    fun download(url: String, fileName: String, folder: String?): String {
        val strings = stringsFor(settings.uiLanguage)
        if (!Downloader.isAllowedUrl(url)) return errorJson(strings.downloadUnsupported)

        if (needsLegacyStoragePermission()) {
            activity.runOnUiThread {
                if (pending == null) {
                    pending = PendingDownload(url, fileName, folder)
                    runCatching {
                        permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }.onFailure { pending = null }
                }
            }
            return JSONObject().put("ok", true).put("pending", true).toString()
        }
        return enqueue(url, fileName, folder)
    }

    /** Нажатие кнопки обновления в настройках. */
    fun startUpdate(update: AppUpdate) {
        val apkUrl = update.apkUrl
        if (apkUrl.isNullOrBlank()) {
            openExternal(update.releaseUrl)
            return
        }
        val apkName = update.apkName ?: "pebblehub-${update.latestVersion}.apk"
        val raw = download(apkUrl, apkName, "pebblehub/${update.latestVersion}")
        val result = parse(raw)
        val strings = stringsFor(settings.uiLanguage)
        if (result?.optBoolean("ok") == true) {
            if (!result.optBoolean("pending")) {
                toast(strings.updateDownloadStarted, Toast.LENGTH_SHORT)
            }
        } else {
            toast(result?.optString("error").orEmpty().ifBlank { strings.downloadFailed }, Toast.LENGTH_LONG)
        }
    }

    /** Открывает скачанный файл в установщике или запускает установленное приложение. */
    fun open(url: String): Boolean {
        val strings = stringsFor(settings.uiLanguage)
        val entry = downloads.completedEntry(url)
        if (entry == null) {
            toast(strings.fileNotFound, Toast.LENGTH_LONG)
            return false
        }
        if (entry.installed) {
            val launchIntent = entry.packageName?.let { activity.packageManager.getLaunchIntentForPackage(it) }
            if (launchIntent != null) {
                try {
                    activity.startActivity(launchIntent)
                    return true
                } catch (_: Exception) {
                    // пакет удалили между проверкой и нажатием — откроем установщик
                }
            }
        }
        val uri = downloads.uriFor(entry.downloadId)
        if (uri == null) {
            downloads.markMissing(url)
            toast(strings.fileNotFound, Toast.LENGTH_LONG)
            return false
        }
        val mimeType = entry.mimeType.ifBlank { "application/octet-stream" }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            activity.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            downloads.markMissing(url)
            toast(strings.openFailed, Toast.LENGTH_LONG)
            false
        } catch (_: Exception) {
            downloads.markMissing(url)
            toast(strings.openFailed, Toast.LENGTH_LONG)
            false
        }
    }

    /** Запасной путь, если WebView сам решил, что ссылка скачиваемая. */
    fun directDownload(url: String, fileName: String) {
        val result = parse(download(url, fileName, "releases"))
        if (result?.optBoolean("ok") != true) {
            val message = result?.optString("error").orEmpty()
                .ifBlank { stringsFor(settings.uiLanguage).downloadFailed }
            toast(message, Toast.LENGTH_LONG)
        }
    }

    private fun onPermissionResult(granted: Boolean) {
        val request = pending
        pending = null
        val strings = stringsFor(settings.uiLanguage)
        if (!granted) {
            toast(strings.downloadPermissionDenied, Toast.LENGTH_LONG)
            return
        }
        if (request == null) return
        activity.lifecycleScope.launch {
            val result = parse(withContext(Dispatchers.IO) { enqueue(request.url, request.fileName, request.folder) })
            val message = if (result?.optBoolean("ok") == true) {
                strings.downloadPermissionGranted
            } else {
                result?.optString("error").orEmpty().ifBlank { strings.downloadFailed }
            }
            toast(message, Toast.LENGTH_SHORT)
        }
    }

    private fun enqueue(url: String, fileName: String, folder: String?): String = try {
        val mimeType = Downloader.mimeTypeFor(Downloader.sanitizeFileName(fileName))
        val id = Downloader.enqueue(activity, url, fileName, folder)
        downloads.recordEnqueued(url = url, downloadId = id, mimeType = mimeType)
        JSONObject().put("ok", true).put("id", id).put("pending", false).toString()
    } catch (_: Throwable) {
        errorJson(stringsFor(settings.uiLanguage).downloadFailed)
    }

    private fun openExternal(url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        runCatching {
            activity.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { addCategory(Intent.CATEGORY_BROWSABLE) },
            )
        }
    }

    private fun needsLegacyStoragePermission(): Boolean =
        Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED

    private fun toast(message: String, duration: Int) {
        activity.runOnUiThread { Toast.makeText(activity, message, duration).show() }
    }

    private fun parse(raw: String): JSONObject? = runCatching { JSONObject(raw) }.getOrNull()

    private fun errorJson(message: String): String =
        JSONObject().put("ok", false).put("error", message).toString()

    private data class PendingDownload(
        val url: String,
        val fileName: String,
        val folder: String?,
    )
}
