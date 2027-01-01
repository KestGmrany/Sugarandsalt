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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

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
 * now and then. OkHttp follows the redirect and keeps a connection pool; the download loops with
 * an HTTP Range request so a dropped connection resumes from the bytes already on disk instead of
 * failing the whole update.
 */
object UpdateDownloader {

    private const val ConnectTimeoutSeconds = 15L
    private const val ReadTimeoutSeconds = 30L
    private const val MaxAttempts = 5
    private const val BufferSize = 64 * 1024

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(ConnectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(ReadTimeoutSeconds, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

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
                        try {
                            Thread.sleep(1_000L * attempt)
                        } catch (_: InterruptedException) {
                            return@withContext UpdateDownloadResult.Failed("interrupted")
                        }
                    }
                    when (val outcome = attemptDownload(url, part) { size -> if (size > 0) expected = size }) {
                        is Outcome.Done -> {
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
                        is Outcome.Retry -> lastError = outcome.reason
                    }
                }
                UpdateDownloadResult.Failed(lastError)
            } catch (error: Throwable) {
                UpdateDownloadResult.Failed(error.message ?: error::class.java.simpleName)
            }
        }

    private sealed interface Outcome {
        data object Done : Outcome
        data class Retry(val reason: String) : Outcome
    }

    private fun attemptDownload(
        url: String,
        part: File,
        onExpectedSize: (Long) -> Unit,
    ): Outcome {
        val existing = if (part.exists()) part.length() else 0L
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "Sugarandsalt")
            .apply { if (existing > 0L) header("Range", "bytes=$existing-") }
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                val code = response.code
                if (code != 200 && code != 206) {
                    return if (code == 416) Outcome.Done else Outcome.Retry("HTTP $code")
                }
                val body = response.body ?: return Outcome.Retry("empty body")
                // 206 keeps the bytes already on disk; 200 means the server ignored Range.
                val append = code == 206
                val contentLength = body.contentLength()
                val rangeStart = if (append) existing else 0L
                if (contentLength > 0L) onExpectedSize(rangeStart + contentLength)

                body.byteStream().use { input ->
                    java.io.FileOutputStream(part, append).use { output ->
                        val buffer = ByteArray(BufferSize)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                Outcome.Done
            }
        } catch (error: Throwable) {
            Outcome.Retry(error.message ?: error::class.java.simpleName)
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
