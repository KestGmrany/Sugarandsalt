package westgerani.kestgmrany.sugarandsalt.diagnostics

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

internal data class ProfileEntry(
    val category: String,
    val event: String,
    val operator: String,
    val tid: Int,
    val startMicros: Long,
    val durationMicros: Long,
    val depth: Int,
    val parentIndex: Int,
)

internal fun convertProfileJson(source: File, target: File): Boolean {
    if (!source.exists()) return false
    val events = readEvents(source) ?: return false
    writeProfileCsv(target, buildEntries(events))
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
        if (fields.size < CsvColumnCount) return@forEach
        entries.add(
            ProfileEntry(
                category = fields[0],
                event = fields[1],
                operator = fields[2],
                tid = fields[3].toIntOrNull() ?: 0,
                startMicros = fields[4].toLongOrNull() ?: 0L,
                durationMicros = fields[5].toLongOrNull() ?: 0L,
                depth = fields[6].toIntOrNull() ?: 0,
                parentIndex = fields[7].toIntOrNull() ?: -1,
            ),
        )
    }
    return entries
}

internal fun writeProfileCsv(target: File, entries: List<ProfileEntry>): File {
    val builder = StringBuilder()
    builder.append("category,event,operator,tid,ts_us,dur_us,depth,parent\n")
    entries.forEach { entry ->
        builder.append(escapeCsv(entry.category)).append(',')
            .append(escapeCsv(entry.event)).append(',')
            .append(escapeCsv(entry.operator)).append(',')
            .append(entry.tid).append(',')
            .append(entry.startMicros).append(',')
            .append(entry.durationMicros).append(',')
            .append(entry.depth).append(',')
            .append(entry.parentIndex).append('\n')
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

private fun buildEntries(events: JSONArray): List<ProfileEntry> {
    val raw = ArrayList<ProfileEntry>(events.length())
    for (index in 0 until events.length()) {
        val event = events.optJSONObject(index) ?: continue
        if (event.optString("ph") != "X") continue
        raw.add(
            ProfileEntry(
                category = event.optString("cat"),
                event = event.optString("name"),
                operator = event.optJSONObject("args")?.optString("op_name").orEmpty(),
                tid = event.optInt("tid"),
                startMicros = event.optLong("ts"),
                durationMicros = event.optLong("dur"),
                depth = 0,
                parentIndex = -1,
            ),
        )
    }
    val ordered = raw.sortedWith(compareBy({ it.tid }, { it.startMicros }))
    val stacks = HashMap<Int, MutableList<Int>>()
    val nested = ArrayList<ProfileEntry>(ordered.size)
    ordered.forEach { entry ->
        val stack = stacks.getOrPut(entry.tid) { mutableListOf() }
        while (stack.isNotEmpty()) {
            val candidate = nested[stack.last()]
            if (candidate.startMicros + candidate.durationMicros <= entry.startMicros) {
                stack.removeAt(stack.size - 1)
            } else {
                break
            }
        }
        val parentIndex = stack.lastOrNull() ?: -1
        nested.add(
            entry.copy(
                depth = stack.size,
                parentIndex = parentIndex,
            ),
        )
        stack.add(nested.size - 1)
    }
    return nested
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

private const val CsvColumnCount = 8
