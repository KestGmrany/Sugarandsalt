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
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class Latest(val current: String) : UpdateCheckResult
    data class Available(val current: String, val latest: String, val url: String, val packageSize: Long? = null) : UpdateCheckResult
    data class Failed(val reason: String) : UpdateCheckResult
}

/**
 * Looks for a newer release on GitHub.
 *
 * The REST API only allows 60 anonymous requests per hour per IP, and a shared VPN exit burns
 * that budget in minutes, so the public releases pages (no quota) are tried first and the API is
 * kept as a fallback. A shared VPN exit is exactly the case where the API answers 403 while the
 * release pages still work.
 */
object UpdateChecker {

    private const val ReleasesPage = "https://github.com/KestGmrany/Sugarandsalt/releases"
    private const val ApiUrl = "https://api.github.com/repos/KestGmrany/Sugarandsalt/releases?per_page=10"
    private const val Agent = "Sugarandsalt"
    private const val TagPattern = "/releases/tag/"

    suspend fun check(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val html = runCatching { fetch(ReleasesPage, "text/html", "$Agent/$currentVersion") }
        html.getOrNull()?.let { body ->
            val latest = latestTag(body)
            if (latest != null) return@withContext compareAndFetch(latest, currentVersion)
        }
        val api = runCatching { fetch(ApiUrl, "application/vnd.github+json", "$Agent/$currentVersion") }
        api.getOrNull()?.let { body ->
            val parsed = parseReleaseList(body, currentVersion)
            if (parsed != null) return@withContext parsed
        }
        val reason = (listOfNotNull(html.exceptionOrNull(), api.exceptionOrNull()))
            .map { it.message ?: it::class.java.simpleName }
            .joinToString("; ")
        UpdateCheckResult.Failed(reason.ifEmpty { "unreachable" })
    }

    private fun compareAndFetch(latest: String, currentVersion: String): UpdateCheckResult {
        if (compareVersions(latest, currentVersion) <= 0) {
            return UpdateCheckResult.Latest(currentVersion)
        }
        val url = runCatching { findApkUrl(latest) }.getOrNull()
        return UpdateCheckResult.Available(
            current = currentVersion,
            latest = latest,
            url = url ?: "$ReleasesPage/download/$latest",
            packageSize = url?.let { sizeOf(it) },
        )
    }

    private fun fetch(url: String, accept: String, userAgent: String): String {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 12_000
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", userAgent)
            }
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection?.disconnect()
        }
    }

    /** Highest release tag mentioned by the releases HTML; the tags are plain links there. */
    private fun latestTag(html: String): String? {
        var best: String? = null
        var start = 0
        while (true) {
            val at = html.indexOf(TagPattern, start)
            if (at < 0) break
            val tag = html.substring(at + TagPattern.length)
                .substringBefore('"')
                .substringBefore('#')
                .substringBefore('?')
                .trim()
            if (tag.isNotEmpty() && !tag.contains("/") && !tag.contains("<")) {
                if (best == null || compareVersions(tag, best) > 0) best = tag
            }
            start = at + TagPattern.length
        }
        return best
    }

    /**
     * The release page loads its asset list as an HTML fragment; the APK link lives in there.
     *
     * Releases ship one signed APK per ABI plus a universal unsigned one, so the asset picked has
     * to match the device: an arm64 phone must not be handed the armeabi-v7a file just because
     * its name happens to be the longest. The universal build is the fallback when the device's
     * ABI has no matching split.
     */
    private fun findApkUrl(tag: String): String? {
        val fragment = fetch("$ReleasesPage/expanded_assets/$tag", "text/html", Agent)
        val hrefs = Regex("href=\"([^\"]+\\.apk)\"").findAll(fragment)
            .map { it.groupValues[1] }
            .filter { it.startsWith("/") }
            .map { "https://github.com$it" }
            .toList()
        if (hrefs.isEmpty()) return null
        val abis = android.os.Build.SUPPORTED_ABIS
        for (abi in abis) {
            hrefs.firstOrNull { it.contains("-$abi-") }?.let { return it }
        }
        return hrefs.firstOrNull { it.contains("-unsigned-") } ?: hrefs.first()
    }

    private fun sizeOf(url: String): Long? = runCatching {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", Agent)
            }
            connection.contentLengthLong.takeIf { it > 0L }
        } finally {
            connection?.disconnect()
        }
    }.getOrNull()

    private fun parseReleaseList(body: String, currentVersion: String): UpdateCheckResult? {
        val releases = runCatching { JSONArray(body) }.getOrNull() ?: return null
        var latestTag: String? = null
        var latestUrl: String? = null
        for (index in 0 until releases.length()) {
            val release = releases.optJSONObject(index) ?: continue
            if (release.optBoolean("draft")) continue
            if (release.optBoolean("prerelease")) continue
            val tag = release.optString("tag_name").trim()
            if (tag.isEmpty()) continue
            if (latestTag == null || compareVersions(tag, latestTag) > 0) {
                latestTag = tag
                latestUrl = assetDownloadUrl(release.optJSONArray("assets"))
                    ?: release.optString("html_url").takeIf { it.startsWith("http") }
            }
        }
        if (latestTag == null) return null
        return if (compareVersions(latestTag, currentVersion) > 0) {
            UpdateCheckResult.Available(
                current = currentVersion,
                latest = latestTag,
                url = latestUrl ?: "",
            )
        } else {
            UpdateCheckResult.Latest(currentVersion)
        }
    }

    private fun assetDownloadUrl(assets: JSONArray?): String? {
        if (assets == null) return null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            if (!asset.optString("name").endsWith(".apk", ignoreCase = true)) continue
            val url = asset.optString("browser_download_url")
            if (url.startsWith("http")) return url
        }
        return null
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
