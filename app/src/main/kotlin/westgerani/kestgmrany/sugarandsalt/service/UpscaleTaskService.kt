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

package westgerani.kestgmrany.sugarandsalt.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import westgerani.kestgmrany.sugarandsalt.MainActivity
import westgerani.kestgmrany.sugarandsalt.R
import java.io.File

object UpscaleTask {

    val running = MutableStateFlow(false)

    val progress = MutableStateFlow(0f)

    val finished = MutableStateFlow(false)

    val outputPath = MutableStateFlow<String?>(null)

    val error = MutableStateFlow<String?>(null)

    fun reset() {
        progress.value = 0f
        finished.value = false
        outputPath.value = null
        error.value = null
    }
}

data class UpscaleRequest(
    val input: String,
    val output: String,
    val param: String,
    val weights: String,
    val scale: Int,
    val tile: Int,
    val overlap: Int,
    val threads: Int,
    val options: String,
)

class UpscaleTaskService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var current: Process? = null

    private var wakeLock: PowerManager.WakeLock? = null

    private fun cliBinary(): File? {
        val native = File(applicationInfo.nativeLibraryDir, CLI_NAME)
        if (native.isFile) return native
        val fallback = File(cacheDir, CLI_NAME)
        if (!fallback.isFile || fallback.length() == 0L) {
            val copied = try {
                assets.open(CLI_NAME).use { input ->
                    fallback.outputStream().use { output -> input.copyTo(output) }
                }
                true
            } catch (_: Throwable) {
                false
            }
            if (!copied) return null
            fallback.setExecutable(true, false)
        }
        return fallback.takeIf { it.isFile }
    }

    private fun command(binary: File, request: UpscaleRequest): String = buildString {
        append("export LD_LIBRARY_PATH=").append(applicationInfo.nativeLibraryDir).append(';')
        append("exec ").append(quote(binary.absolutePath))
        listOf(
            "-i", request.input,
            "-o", request.output,
            "-m", request.param,
            "-w", request.weights,
            "-s", request.scale.toString(),
            "-t", request.tile.toString(),
            "-v", request.overlap.toString(),
            "-j", request.threads.toString(),
            "-x", request.options,
        ).forEach { part -> append(' ').append(quote(part)) }
    }

    private fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            current?.destroy()
            return START_NOT_STICKY
        }
        val request = intent?.toRequest()
        if (request == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        createChannel()
        startForeground(NOTIFICATION_ID, build(0))
        acquireWakeLock()
        UpscaleTask.reset()
        UpscaleTask.running.value = true
        scope.launch { run(request) }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        current?.destroy()
        current = null
        releaseWakeLock()
        super.onDestroy()
    }

    private suspend fun run(request: UpscaleRequest) {
        var code = -1
        var detail: String? = null
        try {
            val binary = cliBinary()
            if (binary == null) {
                detail = "missing $CLI_NAME"
            } else {
                val builder = ProcessBuilder("/system/bin/sh", "-c", command(binary, request))
                builder.redirectErrorStream(true)
                val process = builder.start()
                current = process
                var last = ""
                process.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        val percent = parseProgress(line)
                        if (percent != null) {
                            UpscaleTask.progress.value = percent
                            post((percent * 100f).toInt())
                        } else if (line.isNotBlank()) {
                            last = line
                            Log.d(LOG_TAG, line)
                        }
                    }
                }
                code = process.waitFor()
                if (code != 0) detail = last.ifBlank { "exit $code" }
            }
        } catch (t: Throwable) {
            detail = t.message ?: t::class.java.simpleName
        } finally {
            Log.d(LOG_TAG, "exit " + code + " " + detail.orEmpty())
            current = null
            UpscaleTask.running.value = false
            if (code == 0) {
                UpscaleTask.outputPath.value = request.output
            } else {
                UpscaleTask.error.value = detail ?: "exit $code"
            }
            UpscaleTask.finished.value = true
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun parseProgress(line: String): Float? {
        if (!line.startsWith(PROGRESS_PREFIX)) return null
        val parts = line.trim().split(' ')
        if (parts.size < 3) return null
        val done = parts[1].toFloatOrNull() ?: return null
        val total = parts[2].toFloatOrNull() ?: return null
        if (total <= 0f) return null
        return (done / total).coerceIn(0f, 1f)
    }

    private fun acquireWakeLock() {
        if (wakeLock != null) return
        val manager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MILLIS)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock -> if (lock.isHeld) lock.release() }
        wakeLock = null
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.upscale_task_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.setShowBadge(false)
        manager.createNotificationChannel(channel)
    }

    private fun build(percent: Int): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ncnn)
            .setContentTitle(getString(R.string.upscale_task_title))
            .setContentText(getString(R.string.upscale_task_text))
            .setProgress(100, percent.coerceIn(0, 100), false)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(contentIntent)
            .build()
    }

    private fun post(percent: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, build(percent))
    }

    companion object {

        private const val LOG_TAG = "SrsCli"
        private const val CLI_NAME = "libsrscli.so"
        private const val CHANNEL_ID = "upscale_task"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_START = "westgerani.kestgmrany.sugarandsalt.action.UPSCALE_START"
        private const val ACTION_CANCEL = "westgerani.kestgmrany.sugarandsalt.action.UPSCALE_CANCEL"
        private const val PROGRESS_PREFIX = "PROGRESS"
        private const val EXTRA_INPUT = "input"
        private const val EXTRA_OUTPUT = "output"
        private const val EXTRA_PARAM = "param"
        private const val EXTRA_WEIGHTS = "weights"
        private const val EXTRA_SCALE = "scale"
        private const val EXTRA_TILE = "tile"
        private const val EXTRA_OVERLAP = "overlap"
        private const val EXTRA_THREADS = "threads"
        private const val EXTRA_OPTIONS = "options"
        private const val WAKE_LOCK_TAG = "sugarandsalt:upscale"
        private const val WAKE_LOCK_TIMEOUT_MILLIS = 30L * 60L * 1000L

        fun start(context: Context, request: UpscaleRequest) {
            val intent = Intent(context, UpscaleTaskService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_INPUT, request.input)
                putExtra(EXTRA_OUTPUT, request.output)
                putExtra(EXTRA_PARAM, request.param)
                putExtra(EXTRA_WEIGHTS, request.weights)
                putExtra(EXTRA_SCALE, request.scale)
                putExtra(EXTRA_TILE, request.tile)
                putExtra(EXTRA_OVERLAP, request.overlap)
                putExtra(EXTRA_THREADS, request.threads)
                putExtra(EXTRA_OPTIONS, request.options)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancel(context: Context) {
            val intent = Intent(context, UpscaleTaskService::class.java).setAction(ACTION_CANCEL)
            try {
                context.startService(intent)
            } catch (_: Throwable) {
            }
        }

        private fun Intent.toRequest(): UpscaleRequest? {
            val input = getStringExtra(EXTRA_INPUT) ?: return null
            val output = getStringExtra(EXTRA_OUTPUT) ?: return null
            val param = getStringExtra(EXTRA_PARAM) ?: return null
            val weights = getStringExtra(EXTRA_WEIGHTS) ?: return null
            return UpscaleRequest(
                input = input,
                output = output,
                param = param,
                weights = weights,
                scale = getIntExtra(EXTRA_SCALE, 4),
                tile = getIntExtra(EXTRA_TILE, 256),
                overlap = getIntExtra(EXTRA_OVERLAP, 16),
                threads = getIntExtra(EXTRA_THREADS, 2),
                options = getStringExtra(EXTRA_OPTIONS).orEmpty(),
            )
        }
    }
}
