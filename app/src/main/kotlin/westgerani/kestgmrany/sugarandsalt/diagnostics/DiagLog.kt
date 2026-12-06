package westgerani.kestgmrany.sugarandsalt.diagnostics

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagLog {

    private const val NativeLib = "sugarandsalt"
    private const val DirName = "logs"
    private const val ProfileDirName = "profiles"
    private const val MaxBytes = 4L * 1024L * 1024L

    private val stamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    private val nameStamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)

    @Volatile
    private var logPath: String? = null

    @Synchronized
    fun init(context: Context) {
        if (logPath != null) return
        val file = File(logDir(context), "log_" + nameStamp.format(Date()) + ".log")
        file.parentFile?.mkdirs()
        logPath = file.absolutePath
        try {
            System.loadLibrary(NativeLib)
            nativeRedirectStderr(file.absolutePath)
        } catch (_: Throwable) {
        }
        event("app", "diagnostics started pid=${android.os.Process.myPid()}")
    }

    fun logDir(context: Context): File =
        File(context.filesDir, DirName).apply { mkdirs() }

    fun logFiles(context: Context): List<File> =
        logDir(context).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".log") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    fun profileDir(context: Context): File =
        File(context.cacheDir, ProfileDirName)

    fun profileFiles(context: Context): List<File> {
        val dir = profileDir(context)
        dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?.forEach { json ->
                convertProfileJson(json, File(dir, json.name.substringBeforeLast('.') + ".csv"))
            }
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".csv") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    @Synchronized
    fun event(scope: String, message: String) {
        val path = logPath ?: return
        try {
            val file = File(path)
            if (file.length() > MaxBytes) return
            file.appendText("${stamp.format(Date())} [$scope] $message\n")
        } catch (_: Throwable) {
        }
    }

    private external fun nativeRedirectStderr(path: String): Boolean
}
