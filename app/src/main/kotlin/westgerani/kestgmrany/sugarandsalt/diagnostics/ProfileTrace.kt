package westgerani.kestgmrany.sugarandsalt.diagnostics

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

internal data class ProfileEntry(
    val category: String,
    val event: String,
    val operator: String,
    val durationMicros: Long,
)

internal fun readProfileEntries(file: File): List<ProfileEntry> {
    if (!file.exists()) return emptyList()
    val content = try {
        file.readText()
    } catch (_: Throwable) {
        return emptyList()
    }
    val events = parseEvents(content) ?: return emptyList()
    val entries = ArrayList<ProfileEntry>(events.length())
    for (index in 0 until events.length()) {
        val event = events.optJSONObject(index) ?: continue
        if (event.optString("ph") != "X") continue
        entries.add(
            ProfileEntry(
                category = event.optString("cat"),
                event = event.optString("name"),
                operator = event.optJSONObject("args")?.optString("op_name").orEmpty(),
                durationMicros = event.optLong("dur"),
            ),
        )
    }
    return entries
}

internal fun writeProfileCsv(target: File, entries: List<ProfileEntry>): File {
    val totalMicros = entries.sumOf { it.durationMicros }
    val builder = StringBuilder()
    builder.append("category,event,operator,duration_ms,share_percent\n")
    entries.forEach { entry ->
        val share = if (totalMicros > 0L) {
            entry.durationMicros.toDouble() * 100.0 / totalMicros.toDouble()
        } else {
            0.0
        }
        builder.append(escapeCsv(entry.category)).append(',')
            .append(escapeCsv(entry.event)).append(',')
            .append(escapeCsv(entry.operator)).append(',')
            .append(String.format(Locale.US, "%.3f", entry.durationMicros / 1000.0)).append(',')
            .append(String.format(Locale.US, "%.2f", share)).append('\n')
    }
    target.parentFile?.mkdirs()
    target.writeText(builder.toString())
    return target
}

private fun parseEvents(content: String): JSONArray? {
    try {
        return JSONArray(content)
    } catch (_: Throwable) {
    }
    try {
        return JSONObject(content).optJSONArray("traceEvents")
    } catch (_: Throwable) {
    }
    return null
}

private fun escapeCsv(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n')) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }
