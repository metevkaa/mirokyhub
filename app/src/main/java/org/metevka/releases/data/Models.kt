package org.metevka.releases.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Модели данных, которые приходят из публичного GitHub API, кешируются на устройстве
 * и передаются в WebView как JSON. Никаких HTML-строк из API в UI не попадает:
 * описание релиза парсится в безопасный Markdown уже на стороне страницы.
 */
data class ReleaseAsset(
    val id: Long,
    val name: String,
    val size: Long,
    val contentType: String,
    val downloadUrl: String,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("size", size)
        put("contentType", contentType)
        put("url", downloadUrl)
    }

    companion object {
        fun fromJson(json: JSONObject): ReleaseAsset = ReleaseAsset(
            id = json.optLong("id"),
            name = json.optString("name"),
            size = json.optLong("size"),
            contentType = json.optString("contentType"),
            downloadUrl = json.optString("url"),
        )
    }
}

data class Release(
    val id: Long,
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val publishedAt: String,
    val prerelease: Boolean,
    val assets: List<ReleaseAsset>,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("tagName", tagName)
        put("name", name)
        put("body", body)
        put("htmlUrl", htmlUrl)
        put("publishedAt", publishedAt)
        put("prerelease", prerelease)
        put("assets", JSONArray().apply { assets.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(json: JSONObject): Release = Release(
            id = json.optLong("id"),
            tagName = json.optString("tagName"),
            name = json.optString("name"),
            body = json.optString("body"),
            htmlUrl = json.optString("htmlUrl"),
            publishedAt = json.optString("publishedAt"),
            prerelease = json.optBoolean("prerelease"),
            assets = json.optJSONArray("assets")?.let { array ->
                buildList {
                    for (i in 0 until array.length()) {
                        array.optJSONObject(i)?.let { add(ReleaseAsset.fromJson(it)) }
                    }
                }
            }.orEmpty(),
        )
    }
}

data class RepoReleases(
    val name: String,
    val description: String,
    val htmlUrl: String,
    val releases: List<Release>,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("description", description)
        put("htmlUrl", htmlUrl)
        put("releases", JSONArray().apply { releases.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(json: JSONObject): RepoReleases = RepoReleases(
            name = json.optString("name"),
            description = json.optString("description"),
            htmlUrl = json.optString("htmlUrl"),
            releases = json.optJSONArray("releases")?.let { array ->
                buildList {
                    for (i in 0 until array.length()) {
                        array.optJSONObject(i)?.let { add(Release.fromJson(it)) }
                    }
                }
            }.orEmpty(),
        )
    }
}

/**
 * Последний релиз приложения (репозиторий pebblehub). [differs] — версия отличается от установленной.
 */
data class AppUpdate(
    val latestVersion: String,
    val tagName: String,
    val differs: Boolean,
    val apkUrl: String?,
    val apkName: String?,
    val releaseUrl: String,
)
