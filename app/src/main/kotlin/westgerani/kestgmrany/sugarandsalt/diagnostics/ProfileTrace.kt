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

internal fun convertProfileJson(source: File, target: File): Boolean {
    if (!source.exists()) return false
    val events = readEvents(source) ?: return false
    writeProfileCsv(target, entriesOf(events))
    try {
        source.delete()
    } catch (_: Throwable) {
    }
    return true
}

internal fun readProfileCsv(file: File): List<ProfileEntry> {
    if (!file.exists()) return emptyList()
    val lines = try {
        file.readLines()
    } catch (_: Throwable) {
        return emptyList()
    }
    val entries = ArrayList<ProfileEntry>(lines.size)
    lines.drop(1).forEach { line ->
        if (line.isBlank()) return@forEach
        val fields = splitCsvLine(line)
        if (fields.size < 4) return@forEach
        val durationMicros = (fields[3].toDoubleOrNull() ?: 0.0).times(1000.0).toLong()
        entries.add(
            ProfileEntry(
                category = fields[0],
                event = fields[1],
                operator = fields[2],
                durationMicros = durationMicros,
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

private fun readEvents(file: File): JSONArray? {
    val content = try {
        file.readText()
    } catch (_: Throwable) {
        return null
    }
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

private fun entriesOf(events: JSONArray): List<ProfileEntry> {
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

private fun splitCsvLine(line: String): List<String> {
    val fields = ArrayList<String>()
    val current = StringBuilder()
    var quoted = false
    var index = 0
    while (index < line.length) {
        val char = line[index]
        when {
            quoted -> {
                if (char == '"') {
                    if (index + 1 < line.length && line[index + 1] == '"') {
                        current.append('"')
                        index++
                    } else {
                        quoted = false
                    }
                } else {
                    current.append(char)
                }
            }
            char == '"' -> quoted = true
            char == ',' -> {
                fields.add(current.toString())
                current.setLength(0)
            }
            else -> current.append(char)
        }
        index++
    }
    fields.add(current.toString())
    return fields
}

private fun escapeCsv(value: String): String {
    val flat = value.replace('\n', ' ').replace('\r', ' ')
    return if (flat.contains(',') || flat.contains('"')) {
        "\"" + flat.replace("\"", "\"\"") + "\""
    } else {
        flat
    }
}
