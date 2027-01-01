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
 * Downloads the release APK into the app cache and opens the system installer. Keeping the file in
 * the cache lets the installer read it through our FileProvider, so the browser never has to be
 * involved; only the file path under [apkDir] is exposed by the provider.
 */
object UpdateDownloader {

    private const val ConnectTimeout = 15_000
    private const val ReadTimeout = 60_000

    suspend fun download(context: Context, url: String, fileName: String): UpdateDownloadResult =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val dir = apkDir(context).apply { mkdirs() }
                val target = File(dir, fileName)
                if (target.exists() && target.length() > 0L) {
                    return@withContext UpdateDownloadResult.Ready(target)
                }
                val part = File(dir, "$fileName.part")
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = ConnectTimeout
                    readTimeout = ReadTimeout
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "Sugarandsalt")
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateDownloadResult.Failed("HTTP $code")
                }
                connection.inputStream.use { input ->
                    part.outputStream().use { output -> input.copyTo(output) }
                }
                if (part.length() <= 0L) {
                    part.delete()
                    return@withContext UpdateDownloadResult.Failed("empty file")
                }
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) {
                    part.delete()
                    return@withContext UpdateDownloadResult.Failed("rename failed")
                }
                UpdateDownloadResult.Ready(target)
            } catch (error: Throwable) {
                UpdateDownloadResult.Failed(error.message ?: error::class.java.simpleName)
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
