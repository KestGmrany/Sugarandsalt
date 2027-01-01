/*
 * Copyright 2026 KestGmrany
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package westgerani.kestgmrany.sugarandsalt.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class Latest(val current: String) : UpdateCheckResult
    data class Available(val current: String, val latest: String, val url: String, val packageSize: Long? = null) : UpdateCheckResult
    data class Failed(val reason: String) : UpdateCheckResult
}

/**
 * Checks the GitHub releases feed for the repository. The API is public but rate limited for
 * anonymous clients, so a 403/429 is reported as a failure instead of claiming the app is current.
 */
object UpdateChecker {

    private const val ReleasesUrl = "https://api.github.com/repos/KestGmrany/Sugarandsalt/releases?per_page=10"

    suspend fun check(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(ReleasesUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Sugarandsalt/$currentVersion")
            }
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckResult.Failed("HTTP $code")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val releases = JSONArray(body)
            var latestTag: String? = null
            var latestUrl: String? = null
            var latestSize: Long? = null
            for (index in 0 until releases.length()) {
                val release = releases.optJSONObject(index) ?: continue
                if (release.optBoolean("draft")) continue
                if (release.optBoolean("prerelease")) continue
                val tag = release.optString("tag_name").trim()
                if (tag.isEmpty()) continue
                if (latestTag == null || compareVersions(tag, latestTag) > 0) {
                    latestTag = tag
                    val assets = release.optJSONArray("assets")
                    latestUrl = assetDownloadUrl(assets)
                        ?: release.optString("html_url").takeIf { it.startsWith("http") }
                    latestSize = largestAssetSize(assets)
                }
            }
            if (latestTag == null) {
                return@withContext UpdateCheckResult.Failed("no releases")
            }
            if (compareVersions(latestTag, currentVersion) > 0) {
                UpdateCheckResult.Available(
                    current = currentVersion,
                    latest = latestTag,
                    url = latestUrl ?: "",
                    packageSize = latestSize,
                )
            } else {
                UpdateCheckResult.Latest(currentVersion)
            }
        } catch (error: Throwable) {
            UpdateCheckResult.Failed(error.message ?: error::class.java.simpleName)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Direct download link of the APK attached to the release, so the update button starts the
     * download instead of opening the release web page. Falls back to null when no APK is attached.
     */
    private fun assetDownloadUrl(assets: JSONArray?): String? {
        if (assets == null) return null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val url = asset.optString("browser_download_url")
            if (url.startsWith("http")) return url
        }
        return null
    }

    private fun largestAssetSize(assets: JSONArray?): Long? {
        if (assets == null) return null
        var best: Long? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val size = asset.optLong("size", 0L)
            if (size > 0L && (best == null || size > best)) best = size
        }
        return best
    }

    /**
     * Compares two dotted version strings numerically, so 1.10 > 1.9. A leading "v" and any
     * pre-release suffix (1.2.0-rc1) are ignored; missing components count as zero.
     */
    fun compareVersions(left: String, right: String): Int {
        val a = parse(left)
        val b = parse(right)
        val size = maxOf(a.size, b.size)
        for (index in 0 until size) {
            val x = a.getOrElse(index) { 0 }
            val y = b.getOrElse(index) { 0 }
            if (x != y) return if (x > y) 1 else -1
        }
        return 0
    }

    private fun parse(version: String): List<Int> =
        version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .split('.')
            .mapNotNull { it.toIntOrNull() }
}
