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

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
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
 * GitHub release assets answer with a 302 to a CDN host, and mobile networks are slow enough
 * that a large APK takes a while: a foreground notification shows the progress, and the download
 * resumes with an HTTP Range request when a connection drops.
 */
object UpdateDownloader {

    private const val ChannelId = "update_download"
    private const val NotificationId = 1001
    private const val ConnectTimeoutSeconds = 15L
    private const val ReadTimeoutSeconds = 30L
    private const val MaxAttempts = 5
    private const val BufferSize = 64 * 1024
    private const val ProgressStep = 256 * 1024

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(ConnectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(ReadTimeoutSeconds, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun download(
        context: Context,
        url: String,
        fileName: String,
    ): UpdateDownloadResult = withContext(Dispatchers.IO) {
        try {
            val dir = apkDir(context).apply { mkdirs() }
            val target = File(dir, fileName)
            val part = File(dir, "$fileName.part")
            ensureChannel(context)
            notifyProgress(context, fileName, 0, -1, "下载中…")

            var expected = -1L
            var lastError = "unknown error"
            for (attempt in 1..MaxAttempts) {
                if (attempt > 1) {
                    try {
                        Thread.sleep(1_000L * attempt)
                    } catch (_: InterruptedException) {
                        cancelNotification(context)
                        return@withContext UpdateDownloadResult.Failed("interrupted")
                    }
                }
                when (val outcome = attemptDownload(
                    context = context,
                    url = url,
                    fileName = fileName,
                    part = part,
                ) { size -> if (size > 0) expected = size }) {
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
                        notifyProgress(context, fileName, 100, 1000, "下载完成，点击安装")
                        return@withContext UpdateDownloadResult.Ready(target)
                    }
                    is Outcome.Retry -> lastError = outcome.reason
                }
            }
            cancelNotification(context)
            UpdateDownloadResult.Failed(lastError)
        } catch (error: Throwable) {
            cancelNotification(context)
            UpdateDownloadResult.Failed(error.message ?: error::class.java.simpleName)
        }
    }

    private sealed interface Outcome {
        data object Done : Outcome
        data class Retry(val reason: String) : Outcome
    }

    private fun attemptDownload(
        context: Context,
        url: String,
        fileName: String,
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
                val total = if (contentLength > 0L) rangeStart + contentLength else 0L

                var lastNotified = 0L
                body.byteStream().use { input ->
                    java.io.FileOutputStream(part, append).use { output ->
                        val buffer = ByteArray(BufferSize)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            val written = output.channel.size()
                            if (written - lastNotified >= ProgressStep) {
                                lastNotified = written
                                notifyProgress(
                                    context = context,
                                    fileName = fileName,
                                    percent = progressPercent(written, total),
                                    bytes = written,
                                    text = null,
                                )
                            }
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

    private fun progressPercent(written: Long, total: Long): Int {
        if (total <= 0L) return 0
        return ((written * 100L) / total).toInt().coerceIn(0, 100)
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            ChannelId,
            "更新下载",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "显示更新包的下载进度"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun notifyProgress(
        context: Context,
        fileName: String,
        percent: Int,
        bytes: Long,
        text: String?,
    ) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val builder = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("正在下载 $fileName")
            .setContentText(text ?: if (bytes >= 0) "${bytes / 1024 / 1024} MB" else "")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        if (bytes >= 0L) {
            builder.setProgress(100, percent, percent <= 0)
        } else {
            builder.setProgress(0, 0, true)
        }
        manager.notify(NotificationId, builder.build())
    }

    private fun cancelNotification(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(NotificationId)
    }

    /**
     * Result of trying to hand a finished APK to the system installer.
     *
     * A normal app cannot install silently: "Install unknown apps" and the final confirm sheet are
     * both system owned dialogs. This only ever asks the system to show them.
     */
    sealed interface InstallOutcome {
        /** The system confirm sheet is on screen, the user only has to accept it. */
        data object Started : InstallOutcome

        /** "Install unknown apps" was not granted; the settings page for it is now open. */
        data object PermissionRequired : InstallOutcome

        /** No installer could be resolved or the activity could not be started. */
        data object Failed : InstallOutcome
    }

    /**
     * Starts the system installer for [file]. When the install permission is missing the caller
     * gets [InstallOutcome.PermissionRequired] and [pendingFile] remembers the APK so the screen
     * can resume the install as soon as the user comes back from the settings page.
     */
    fun install(context: Context, file: File): InstallOutcome {
        if (!file.exists() || file.length() <= 0L) return InstallOutcome.Failed
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        if (needsPermission) {
            pendingFile = file
            awaitingPermission = true
            return if (openInstallPermission(context)) {
                InstallOutcome.PermissionRequired
            } else {
                InstallOutcome.Failed
            }
        }
        pendingFile = null
        val started = startInstaller(context, file)
        if (!started) openInstallPermission(context)
        return if (started) InstallOutcome.Started else InstallOutcome.Failed
    }

    /** APK waiting for the user to come back from the settings page, null when there is none. */
    @Volatile
    private var awaitingPermission: Boolean = false

    /** True after the settings page was opened, so the screen knows a resume can continue. */
    fun isAwaitingPermission(): Boolean = awaitingPermission

    /** APK waiting for the install permission to be granted, null when there is none. */
    @Volatile
    private var pendingFile: File? = null

    /**
     * Called when the settings screen resumes after the user granted the install permission.
     * Returns true when the installer was started, so the caller can tell the user to confirm.
     */
    fun resumePendingInstall(context: Context): Boolean {
        val file = pendingFile ?: return false
        awaitingPermission = false
        if (!file.exists() || file.length() <= 0L) {
            pendingFile = null
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return false
        }
        pendingFile = null
        return startInstaller(context, file)
    }

    /** Opens the system installer for [file] once the install permission is granted. */
    private fun startInstaller(context: Context, file: File): Boolean {
        val intent = installIntent(context, file) ?: return false
        return try {
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun installIntent(context: Context, file: File): Intent? {
        val uri = try {
            FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        } catch (_: Throwable) {
            return null
        }
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun openInstallPermission(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:" + context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun apkDir(context: Context): File = File(context.cacheDir, "updates")
}
