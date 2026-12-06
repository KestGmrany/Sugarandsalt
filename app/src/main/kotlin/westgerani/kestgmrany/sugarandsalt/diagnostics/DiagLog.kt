package westgerani.kestgmrany.sugarandsalt.diagnostics

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagLog {

    private const val NativeLib = "sugarandsalt"
    private const val DirName = "logs"
    private const val FileName = "diag.log"
    private const val ProfileDirName = "profiles"
    private const val ConfigFileName = "session_config.txt"
    private const val MaxBytes = 4L * 1024L * 1024L
    private const val TailLines = 500

    private val stamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    @Volatile
    private var logPath: String? = null

    @Synchronized
    fun init(context: Context) {
        if (logPath != null) return
        val file = logFile(context)
        file.parentFile?.mkdirs()
        logPath = file.absolutePath
        try {
            System.loadLibrary(NativeLib)
            nativeRedirectStderr(file.absolutePath)
        } catch (_: Throwable) {
        }
        event("app", "diagnostics started pid=${android.os.Process.myPid()}")
    }

    fun logFile(context: Context): File =
        File(File(context.filesDir, DirName).apply { mkdirs() }, FileName)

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

    fun profileFile(context: Context, name: String): File =
        File(profileDir(context), name)

    fun sessionConfigFile(context: Context): File =
        File(profileDir(context), ConfigFileName)

    fun writeSessionConfig(workDir: File?, lines: List<String>) {
        if (workDir == null) return
        try {
            val dir = File(workDir, ProfileDirName).apply { mkdirs() }
            File(dir, ConfigFileName).writeText(lines.joinToString("\n"))
        } catch (_: Throwable) {
        }
    }

    @Synchronized
    fun event(scope: String, message: String) {
        val path = logPath ?: return
        try {
            val file = File(path)
            if (file.length() > MaxBytes) file.writeText("")
            file.appendText("${stamp.format(Date())} [$scope] $message\n")
        } catch (_: Throwable) {
        }
    }

    fun tail(context: Context, lines: Int = TailLines): String {
        val file = logFile(context)
        if (!file.exists()) return ""
        return runCatching {
            file.readLines().takeLast(lines).joinToString("\n")
        }.getOrDefault("")
    }

    fun clear(context: Context) {
        try {
            logFile(context).writeText("")
        } catch (_: Throwable) {
        }
    }

    private external fun nativeRedirectStderr(path: String): Boolean
}
