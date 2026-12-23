package org.metevka.releases.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Последний успешный публичный ответ GitHub. Приложение показывает только публичные
 * репозитории, поэтому кеш один. Файл новой версии (`releases_cache_v2`) не пересекается
 * со старым кешем 0.1.0, где могли лежать приватные релизы.
 */
class ReleasesCache(context: Context) {

    data class Snapshot(val savedAt: Long, val repos: List<RepoReleases>)

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Snapshot? {
        val raw = prefs.getString(KEY_REPOS, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val array = root.optJSONArray("repos") ?: JSONArray()
            val repos = buildList {
                for (i in 0 until array.length()) array.optJSONObject(i)?.let { add(RepoReleases.fromJson(it)) }
            }.filterNot {
                // Кеш старых версий мог содержать сам репозиторий приложения — в списке модов ему не место.
                it.name.equals(GitHubReleasesRepository.APP_REPO, ignoreCase = true)
            }
            Snapshot(savedAt = root.optLong("savedAt"), repos = repos)
        }.getOrNull()
    }

    fun save(repos: List<RepoReleases>) {
        val root = JSONObject().apply {
            put("savedAt", System.currentTimeMillis())
            put("repos", JSONArray().apply { repos.forEach { put(it.toJson()) } })
        }
        prefs.edit().putString(KEY_REPOS, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "releases_cache_v2"
        private const val KEY_REPOS = "public_repos"

        /**
         * Один раз чистит данные версии 0.1.0: зашифрованный токен и кеш, в котором
         * могли оставаться приватные релизы. В 0.2.0 приватного доступа больше нет.
         */
        fun clearLegacy(context: Context) {
            context.deleteSharedPreferences("secrets_v1")
            context.deleteSharedPreferences("releases_cache_v1")
        }
    }
}
