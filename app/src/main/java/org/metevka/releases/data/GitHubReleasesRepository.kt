package org.metevka.releases.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.zip.GZIPInputStream

class GitHubApiException(
    val kind: Kind,
    val status: Int = 0,
) : Exception("GitHub API: ${kind.name}${if (status != 0) " ($status)" else ""}") {
    enum class Kind { NETWORK, RATE_LIMITED, NOT_FOUND, SERVER, OTHER }
}

/** Публичные релизы metevkaa. Репозиторий приложения скрыт из ленты и проверяется отдельно. */
class GitHubReleasesRepository {

    suspend fun fetchReleases(): List<RepoReleases> = withContext(Dispatchers.IO) {
        val headers = fetchPublicRepoHeaders()
        val limit = Semaphore(4)
        coroutineScope {
            headers.map { header -> async { limit.withPermit { fetchRepo(header) } } }.awaitAll()
        }
            .filter { it.releases.isNotEmpty() }
            .sortedByDescending { it.releases.firstOrNull()?.publishedAt.orEmpty() }
    }

    /** Последний релиз приложения или null, если релизов нет / репозиторий недоступен. */
    suspend fun fetchLatestAppUpdate(currentVersionName: String): AppUpdate? = withContext(Dispatchers.IO) {
        val releases = try {
            JSONArray(get("/repos/$OWNER/$APP_REPO/releases?per_page=30"))
        } catch (e: GitHubApiException) {
            if (e.kind == GitHubApiException.Kind.NOT_FOUND) return@withContext null
            throw e
        }

        var bestTag: String? = null
        var bestRelease: JSONObject? = null
        for (i in 0 until releases.length()) {
            val item = releases.optJSONObject(i) ?: continue
            if (item.optBoolean("draft")) continue
            val tag = item.optString("tag_name")
            if (VersionName.compare(tag, tag) == null) continue
            if (bestTag == null || (VersionName.compare(tag, bestTag) ?: 0) > 0) {
                bestTag = tag
                bestRelease = item
            }
        }

        val tag = bestTag ?: return@withContext null
        val release = bestRelease ?: return@withContext null
        val apk = selectApkAsset(release.optJSONArray("assets"))
        AppUpdate(
            latestVersion = VersionName.displayName(tag),
            tagName = tag,
            differs = VersionName.differs(tag, currentVersionName),
            apkUrl = apk?.second,
            apkName = apk?.first,
            releaseUrl = release.optString("html_url"),
        )
    }

    /** Release-APK обновления; debug-сборка не предлагается. */
    private fun selectApkAsset(assets: JSONArray?): Pair<String, String>? {
        if (assets == null) return null
        var fallback: Pair<String, String>? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            if (asset.optString("state", "uploaded") != "uploaded") continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (name.isBlank() || url.isBlank()) continue
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            if (name.contains("debug", ignoreCase = true)) continue
            if (name.contains("release", ignoreCase = true)) return name to url
            if (fallback == null) fallback = name to url
        }
        return fallback
    }

    private fun fetchPublicRepoHeaders(): List<RepoHeader> {
        val root = JSONArray(get("/users/$OWNER/repos?per_page=100&type=owner&sort=updated"))
        val result = ArrayList<RepoHeader>()
        for (i in 0 until root.length()) {
            val item = root.optJSONObject(i) ?: continue
            val owner = item.optJSONObject("owner")?.optString("login").orEmpty()
            if (!owner.equals(OWNER, ignoreCase = true)) continue
            if (item.optBoolean("fork") || item.optBoolean("private")) continue
            val name = item.optString("name")
            if (name.isBlank() || name.equals(APP_REPO, ignoreCase = true)) continue
            result += RepoHeader(
                name = name,
                description = item.optString("description"),
                htmlUrl = item.optString("html_url"),
            )
        }
        return result
    }

    private fun fetchRepo(header: RepoHeader): RepoReleases {
        val array = JSONArray(get("/repos/$OWNER/${encodeSegment(header.name)}/releases?per_page=10"))
        val releases = buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                if (item.optBoolean("draft")) continue

                val assetsArray = item.optJSONArray("assets")
                val assets = buildList {
                    if (assetsArray != null) {
                        for (j in 0 until assetsArray.length()) {
                            val asset = assetsArray.optJSONObject(j) ?: continue
                            if (asset.optString("state", "uploaded") != "uploaded") continue
                            val name = asset.optString("name")
                            val url = asset.optString("browser_download_url")
                            if (name.isBlank() || url.isBlank()) continue
                            add(
                                ReleaseAsset(
                                    id = asset.optLong("id"),
                                    name = name,
                                    size = asset.optLong("size"),
                                    contentType = asset.optString("content_type"),
                                    downloadUrl = url,
                                ),
                            )
                        }
                    }
                }
                if (assets.isEmpty()) continue

                val tag = item.optString("tag_name")
                val title = item.optString("name").ifBlank { tag }.ifBlank { "Release" }
                add(
                    Release(
                        id = item.optLong("id"),
                        tagName = tag,
                        name = title,
                        body = item.optString("body"),
                        htmlUrl = item.optString("html_url"),
                        publishedAt = item.optString("published_at").ifBlank { item.optString("created_at") },
                        prerelease = item.optBoolean("prerelease"),
                        assets = assets,
                    ),
                )
            }
        }.sortedByDescending { it.publishedAt }

        return RepoReleases(
            name = header.name,
            description = header.description,
            htmlUrl = header.htmlUrl,
            releases = releases,
        )
    }

    private fun get(path: String): String {
        val connection = try {
            (URL(API_BASE + path).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Accept-Encoding", "gzip")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", USER_AGENT)
            }
        } catch (e: IOException) {
            throw GitHubApiException(GitHubApiException.Kind.NETWORK)
        }

        try {
            val code = connection.responseCode
            if (code in 200..299) {
                val stream = connection.inputStream
                val decoded = if (connection.contentEncoding.equals("gzip", ignoreCase = true)) {
                    GZIPInputStream(stream)
                } else {
                    stream
                }
                return decoded.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            val remaining = connection.getHeaderField("X-RateLimit-Remaining")
            val retryAfter = connection.getHeaderField("Retry-After")
            val kind = when {
                (code == 403 || code == 429) && (remaining == "0" || !retryAfter.isNullOrBlank()) -> GitHubApiException.Kind.RATE_LIMITED
                code == 404 -> GitHubApiException.Kind.NOT_FOUND
                code in 500..599 -> GitHubApiException.Kind.SERVER
                else -> GitHubApiException.Kind.OTHER
            }
            throw GitHubApiException(kind, code)
        } catch (e: GitHubApiException) {
            throw e
        } catch (e: IOException) {
            throw GitHubApiException(GitHubApiException.Kind.NETWORK)
        } finally {
            connection.disconnect()
        }
    }

    private data class RepoHeader(
        val name: String,
        val description: String,
        val htmlUrl: String,
    )

    companion object {
        const val OWNER = "metevkaa"
        const val APP_REPO = "pebblehub"

        private const val API_BASE = "https://api.github.com"
        private const val USER_AGENT = "Pebblehub/0.1.0 (Android)"

        private fun encodeSegment(value: String): String =
            URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }
}
