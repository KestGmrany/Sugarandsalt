package westgerani.kestgmrany.sugarandsalt.diagnostics

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

internal data class ProfileOperator(
    val name: String,
    val count: Int,
    val totalMicros: Long,
) {
    val averageMicros: Long
        get() = if (count > 0) totalMicros / count else 0L
}

internal fun readProfileOperators(file: File): List<ProfileOperator> {
    if (!file.exists()) return emptyList()
    val content = try {
        file.readText()
    } catch (_: Throwable) {
        return emptyList()
    }
    val events = parseEvents(content) ?: return emptyList()
    val nodeTotals = collectTotals(events, onlyNodes = true)
    val totals = if (nodeTotals.isEmpty()) collectTotals(events, onlyNodes = false) else nodeTotals
    return totals
        .map { (name, slot) -> ProfileOperator(name, slot[0].toInt(), slot[1]) }
        .sortedByDescending { it.totalMicros }
}

internal fun writeProfileCsv(target: File, operators: List<ProfileOperator>): File {
    val totalMicros = operators.sumOf { it.totalMicros }
    val builder = StringBuilder()
    builder.append("operator,count,total_ms,average_ms,share_percent\n")
    operators.forEach { op ->
        val share = if (totalMicros > 0L) op.totalMicros.toDouble() * 100.0 / totalMicros.toDouble() else 0.0
        builder.append(escapeCsv(op.name)).append(',')
            .append(op.count).append(',')
            .append(String.format(Locale.US, "%.3f", op.totalMicros / 1000.0)).append(',')
            .append(String.format(Locale.US, "%.3f", op.averageMicros / 1000.0)).append(',')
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

private fun collectTotals(events: JSONArray, onlyNodes: Boolean): Map<String, LongArray> {
    val totals = LinkedHashMap<String, LongArray>()
    for (index in 0 until events.length()) {
        val event = events.optJSONObject(index) ?: continue
        if (event.optString("ph") != "X") continue
        val isNode = event.optString("cat") == "Node"
        if (onlyNodes && !isNode) continue
        val opName = event.optJSONObject("args")?.optString("op_name").orEmpty()
        val name = opName.ifEmpty { event.optString("name").removeSuffix("_kernel_time") }
        if (name.isEmpty()) continue
        val slot = totals.getOrPut(name) { LongArray(2) }
        slot[0] += 1L
        slot[1] += event.optLong("dur")
    }
    return totals
}

private fun escapeCsv(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n')) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }
