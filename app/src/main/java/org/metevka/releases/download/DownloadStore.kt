package org.metevka.releases.download

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class DownloadEntry(
    val url: String,
    val downloadId: Long,
    val mimeType: String,
    val completed: Boolean,
    val packageName: String? = null,
    val apkVersionCode: Long? = null,
    val installed: Boolean = false,
)

data class DownloadStates(
    val completed: Set<String> = emptySet(),
    val installed: Set<String> = emptySet(),
    val active: Set<String> = emptySet(),
)

/**
 * Состояние файлов, скачанных через приложение: URL -> загрузка DownloadManager.
 * completed — файл на диске и открывается; installed — APK уже установлен; active — качается.
 */
class DownloadStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val apkInspector = ApkInspector(appContext, manager)
    private val lock = Any()
    private val workLock = Any()
    private val entries = LinkedHashMap<String, DownloadEntry>()
    private var reconciled = false

    private val _states = MutableStateFlow(DownloadStates())
    val states: StateFlow<DownloadStates> = _states.asStateFlow()

    @Volatile
    var onDownloadFailed: ((String) -> Unit)? = null

    init {
        loadLocked()
    }

    fun recordEnqueued(url: String, downloadId: Long, mimeType: String) {
        synchronized(lock) {
            entries[url] = DownloadEntry(url = url, downloadId = downloadId, mimeType = mimeType, completed = false)
            persistLocked()
            publishLocked()
        }
    }

    fun onDownloadComplete(downloadId: Long) {
        synchronized(workLock) {
            val entry = synchronized(lock) { entries.values.firstOrNull { it.downloadId == downloadId } } ?: return
            val status = verifiedStatus(downloadId)
            var changed = false
            var becameCompleted = false
            var notifyFailure = false
            synchronized(lock) {
                val current = entries[entry.url]
                if (current == null || current.downloadId != downloadId) return
                if (applyStatusLocked(current, status)) {
                    changed = true
                    becameCompleted = entries[entry.url]?.completed == true
                    notifyFailure = status == null || status == DownloadManager.STATUS_FAILED
                }
            }
            if (changed) {
                if (becameCompleted) resolveApkState(entry.url)
                synchronized(lock) {
                    persistLocked()
                    publishLocked()
                }
            }
            if (notifyFailure) onDownloadFailed?.invoke(entry.url)
        }
    }

    /** Сверка при возврате в приложение: первый раз полная, затем активные загрузки и установленные APK. */
    fun refreshInstalledStates() {
        synchronized(workLock) {
            if (!reconciled) {
                reconcileInternal()
                return
            }
            var changed = false
            var failedUrl: String? = null
            val active = synchronized(lock) { entries.values.filter { !it.completed }.toList() }
            for (entry in active) {
                val status = verifiedStatus(entry.downloadId)
                var completedNow = false
                var failed = false
                synchronized(lock) {
                    val current = entries[entry.url]
                    if (current != null && current.downloadId == entry.downloadId &&
                        applyStatusLocked(current, status)
                    ) {
                        changed = true
                        completedNow = entries[entry.url]?.completed == true
                        failed = status == null || status == DownloadManager.STATUS_FAILED
                    }
                }
                if (completedNow && resolveApkState(entry.url)) changed = true
                if (failed) failedUrl = entry.url
            }
            val apkUrls = synchronized(lock) {
                entries.values.filter { it.completed && it.isApk() }.map { it.url }
            }
            for (url in apkUrls) {
                if (resolveApkState(url)) changed = true
            }
            if (changed) {
                synchronized(lock) {
                    persistLocked()
                    publishLocked()
                }
            }
            failedUrl?.let { onDownloadFailed?.invoke(it) }
        }
    }

    private fun reconcileInternal() {
        val snapshot = synchronized(lock) { entries.values.toList() }
        for (entry in snapshot) {
            val status = verifiedStatus(entry.downloadId)
            synchronized(lock) {
                val current = entries[entry.url]
                if (current != null && current.downloadId == entry.downloadId) {
                    applyStatusLocked(current, status)
                }
            }
        }
        val completedApkUrls = synchronized(lock) {
            entries.values.filter { it.completed && it.isApk() }.map { it.url }
        }
        for (url in completedApkUrls) resolveApkState(url)
        synchronized(lock) {
            persistLocked()
            publishLocked()
            reconciled = true
        }
    }

    fun completedEntry(url: String): DownloadEntry? =
        synchronized(lock) { entries[url]?.takeIf { it.completed } }

    fun markMissing(url: String) {
        synchronized(lock) {
            if (entries.remove(url) != null) {
                persistLocked()
                publishLocked()
            }
        }
    }

    fun uriFor(downloadId: Long): Uri? =
        runCatching { manager.getUriForDownloadedFile(downloadId) }.getOrNull()

    private fun resolveApkState(url: String): Boolean {
        val entry = synchronized(lock) { entries[url] } ?: return false
        if (!entry.completed || !entry.isApk()) return false

        var packageName = entry.packageName
        var versionCode = entry.apkVersionCode
        if (packageName.isNullOrBlank() || versionCode == null) {
            val info = apkInspector.inspect(entry.downloadId)
            if (info != null) {
                packageName = info.first
                versionCode = info.second
            }
        }
        val installed = apkInspector.isInstalledAtLeast(packageName, versionCode)
        synchronized(lock) {
            val current = entries[url] ?: return false
            if (!current.completed || current.downloadId != entry.downloadId) return false
            val updated = current.copy(packageName = packageName, apkVersionCode = versionCode, installed = installed)
            if (updated == current) return false
            entries[url] = updated
            return true
        }
    }

    private fun applyStatusLocked(entry: DownloadEntry, status: Int?): Boolean {
        return when (status) {
            DownloadManager.STATUS_SUCCESSFUL -> {
                val mime = queryStringColumn(entry.downloadId, DownloadManager.COLUMN_MEDIA_TYPE)
                    ?.takeIf { it.isNotBlank() } ?: entry.mimeType
                entries[entry.url] = entry.copy(completed = true, mimeType = mime)
                true
            }
            DownloadManager.STATUS_FAILED, null -> {
                entries.remove(entry.url)
                true
            }
            else -> {
                if (!entry.completed) {
                    false
                } else {
                    entries[entry.url] = entry.copy(completed = false)
                    true
                }
            }
        }
    }

    /** Успешной считается только загрузка, для которой есть URI и читаемый файл. */
    private fun verifiedStatus(downloadId: Long): Int? {
        val status = queryIntColumn(downloadId, DownloadManager.COLUMN_STATUS) ?: return null
        if (status != DownloadManager.STATUS_SUCCESSFUL) return status
        if (uriFor(downloadId) == null) return null
        return if (downloadedFileExists(downloadId)) status else null
    }

    private fun downloadedFileExists(downloadId: Long): Boolean =
        runCatching { manager.openDownloadedFile(downloadId)?.use { true } ?: false }.getOrDefault(false)

    private fun queryIntColumn(downloadId: Long, column: String): Int? {
        val cursor = runCatching {
            manager.query(DownloadManager.Query().setFilterById(downloadId))
        }.getOrNull() ?: return null
        cursor.use {
            if (!it.moveToFirst()) return null
            val index = it.getColumnIndex(column)
            return if (index >= 0 && !it.isNull(index)) it.getInt(index) else null
        }
    }

    private fun queryStringColumn(downloadId: Long, column: String): String? {
        val cursor = runCatching {
            manager.query(DownloadManager.Query().setFilterById(downloadId))
        }.getOrNull() ?: return null
        cursor.use {
            if (!it.moveToFirst()) return null
            val index = it.getColumnIndex(column)
            return if (index >= 0 && !it.isNull(index)) it.getString(index) else null
        }
    }

    private fun publishLocked() {
        val values = entries.values
        _states.value = DownloadStates(
            completed = values.filter { it.completed }.map { it.url }.toSet(),
            installed = values.filter { it.completed && it.installed }.map { it.url }.toSet(),
            active = values.filter { !it.completed }.map { it.url }.toSet(),
        )
    }

    private fun persistLocked() {
        val array = JSONArray()
        for (entry in entries.values) {
            array.put(
                JSONObject().apply {
                    put("url", entry.url)
                    put("downloadId", entry.downloadId)
                    put("mimeType", entry.mimeType)
                    put("completed", entry.completed)
                    entry.packageName?.let { put("packageName", it) }
                    entry.apkVersionCode?.let { put("apkVersionCode", it) }
                    put("installed", entry.installed)
                },
            )
        }
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }

    private fun loadLocked() {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val url = item.optString("url")
                if (url.isBlank()) continue
                val packageName = if (item.has("packageName") && !item.isNull("packageName")) {
                    item.optString("packageName").takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val apkVersionCode = item.optLong("apkVersionCode", 0L).takeIf { it > 0L }
                entries[url] = DownloadEntry(
                    url = url,
                    downloadId = item.optLong("downloadId"),
                    mimeType = item.optString("mimeType").ifBlank { "application/octet-stream" },
                    completed = item.optBoolean("completed"),
                    packageName = packageName,
                    apkVersionCode = apkVersionCode,
                    installed = item.optBoolean("installed"),
                )
            }
        }
    }

    private fun DownloadEntry.isApk(): Boolean = mimeType.equals(APK_MIME, ignoreCase = true)

    private companion object {
        const val PREFS_NAME = "downloads_v1"
        const val KEY_ENTRIES = "entries"
        const val APK_MIME = "application/vnd.android.package-archive"
    }
}
