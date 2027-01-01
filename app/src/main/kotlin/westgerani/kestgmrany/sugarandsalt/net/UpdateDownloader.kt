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

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Result of downloading the update package. */
sealed interface UpdateDownloadResult {
    data class Ready(val file: File) : UpdateDownloadResult
    data class Failed(val reason: String) : UpdateDownloadResult
}

/**
 * Downloads the release APK into the app cache and opens the system installer. The file lives in
 * the cache and is exposed to the installer through our FileProvider, so the browser never has
 * to be involved.
 *
 * GitHub release assets answer with a 302 to a CDN host, and mobile networks drop a long transfer
 * now and then; a plain single-shot GET then fails with "unexpected end of stream". The download
 * therefore retries, resumes from the bytes already on disk with an HTTP Range request, and only
 * reports success once the received length matches the expected size.
 */
object UpdateDownloader {

    private const val ConnectTimeout = 15_000
    private const val ReadTimeout = 30_000
    private const val MaxAttempts = 6
    private const val BufferSize = 64 * 1024

    suspend fun download(context: Context, url: String, fileName: String): UpdateDownloadResult =
        withContext(Dispatchers.IO) {
            try {
                val dir = apkDir(context).apply { mkdirs() }
                val target = File(dir, fileName)
                val part = File(dir, "$fileName.part")

                var expected = -1L
                var lastError = "unknown error"
                for (attempt in 1..MaxAttempts) {
                    if (attempt > 1) {
                        // Back off a little before retrying; long enough for a flaky radio to settle.
                        try {
                            Thread.sleep(1_000L * attempt)
                        } catch (_: InterruptedException) {
                            return@withContext UpdateDownloadResult.Failed("interrupted")
                        }
                    }
                    val result = attemptDownload(url, part) { size -> if (size > 0) expected = size }
                    when (result) {
                        is Attempt.Done -> {
                            if (expected > 0 && part.length() != expected) {
                                lastError = "size mismatch ${part.length()}/$expected"
                                continue
                            }
                            if (target.exists()) target.delete()
                            if (!part.renameTo(target)) {
                                lastError = "rename failed"
                                continue
                            }
                            return@withContext UpdateDownloadResult.Ready(target)
                        }
                        is Attempt.Retry -> lastError = result.reason
                    }
                }
                UpdateDownloadResult.Failed(lastError)
            } catch (error: Throwable) {
                UpdateDownloadResult.Failed(error.message ?: error::class.java.simpleName)
            }
        }

    private sealed interface Attempt {
        data object Done : Attempt
        data class Retry(val reason: String) : Attempt
    }

    private fun attemptDownload(
        url: String,
        part: File,
        onExpectedSize: (Long) -> Unit,
    ): Attempt {
        var connection: HttpURLConnection? = null
        try {
            val existing = if (part.exists()) part.length() else 0L
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = ConnectTimeout
                readTimeout = ReadTimeout
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "Sugarandsalt")
                if (existing > 0L) setRequestProperty("Range", "bytes=$existing-")
            }
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_OK) {
                // Server ignored Range and starts over.
                part.delete()
            } else if (code != HttpURLConnection.HTTP_PARTIAL && code != HttpURLConnection.HTTP_OK) {
                if (code == 416) {
                    // Nothing left to fetch; the file is already complete.
                    return Attempt.Done
                }
                return Attempt.Retry("HTTP $code")
            }
            val contentLength = connection.contentLengthLong
            val rangeStart = if (code == HttpURLConnection.HTTP_PARTIAL) existing else 0L
            if (contentLength > 0L) onExpectedSize(rangeStart + contentLength)

            connection.inputStream.use { input ->
                java.io.FileOutputStream(part, code == HttpURLConnection.HTTP_PARTIAL).use { output ->
                    val buffer = ByteArray(BufferSize)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            return Attempt.Done
        } catch (error: Throwable) {
            val message = error.message ?: error::class.java.simpleName
            return Attempt.Retry(message)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Starts the system installer for [file]. Returns false when the caller has to grant the
     * install permission first (Android shows that switch on the app's details page) or when no
     * installer could be resolved.
     */
    fun install(context: Context, file: File): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            openInstallPermission(context)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun openInstallPermission(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:" + context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    private fun apkDir(context: Context): File = File(context.cacheDir, "updates")
}
