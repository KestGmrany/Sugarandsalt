package westgerani.kestgmrany.sugarandsalt.diagnostics

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal data class ProfileEntry(
    val category: String,
    val event: String,
    val operator: String,
    val tid: Int,
    val startMicros: Long,
    val durationMicros: Long,
    val depth: Int,
    val parentIndex: Int,
    val provider: String,
    val nodeIndex: Int,
    val activationBytes: Long,
    val peakBytes: Long,
    val requestedBytes: Long,
    val inputShape: String,
    val outputShape: String,
    val core: Int,
)

internal data class OperatorTotal(
    val operator: String,
    val count: Int,
    val totalMicros: Long,
)

internal data class ProviderTotal(
    val provider: String,
    val count: Int,
    val totalMicros: Long,
)

internal data class MemoryTotal(
    val operator: String,
    val activationBytes: Long,
    val peakBytes: Long,
)

internal data class SessionTotals(
    val loadMicros: Long,
    val initMicros: Long,
    val runCount: Int,
    val runTotalMicros: Long,
) {
    val runAverageMicros: Long
        get() = if (runCount > 0) runTotalMicros / runCount else 0L
}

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
        if (fields.size < MinCsvColumns) return@forEach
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
                provider = fields.getOrElse(8) { "" },
                nodeIndex = fields.getOrElse(9) { "-1" }.toIntOrNull() ?: -1,
                activationBytes = fields.getOrElse(10) { "0" }.toLongOrNull() ?: 0L,
                peakBytes = fields.getOrElse(11) { "0" }.toLongOrNull() ?: 0L,
                requestedBytes = fields.getOrElse(12) { "0" }.toLongOrNull() ?: 0L,
                inputShape = fields.getOrElse(13) { "" },
                outputShape = fields.getOrElse(14) { "" },
                core = fields.getOrElse(15) { "-1" }.toIntOrNull() ?: -1,
            ),
        )
    }
    return entries
}

internal fun writeProfileCsv(target: File, entries: List<ProfileEntry>): File {
    val builder = StringBuilder()
    builder.append(
        "category,event,operator,tid,ts_us,dur_us,depth,parent," +
            "provider,node_index,activation_bytes,peak_bytes,requested_bytes,input_shape,output_shape,core\n",
    )
    entries.forEach { entry ->
        builder.append(escapeCsv(entry.category)).append(',')
            .append(escapeCsv(entry.event)).append(',')
            .append(escapeCsv(entry.operator)).append(',')
            .append(entry.tid).append(',')
            .append(entry.startMicros).append(',')
            .append(entry.durationMicros).append(',')
            .append(entry.depth).append(',')
            .append(entry.parentIndex).append(',')
            .append(escapeCsv(entry.provider)).append(',')
            .append(entry.nodeIndex).append(',')
            .append(entry.activationBytes).append(',')
            .append(entry.peakBytes).append(',')
            .append(entry.requestedBytes).append(',')
            .append(escapeCsv(entry.inputShape)).append(',')
            .append(escapeCsv(entry.outputShape)).append(',')
            .append(entry.core).append('\n')
    }
    target.parentFile?.mkdirs()
    target.writeText(builder.toString())
    return target
}

internal fun summarizeByOperator(entries: List<ProfileEntry>): List<OperatorTotal> {
    val totals = LinkedHashMap<String, LongArray>()
    entries.filter { it.category == "Node" }.forEach { entry ->
        val name = entry.operator.ifEmpty { entry.event.removeSuffix("_kernel_time") }
        val slot = totals.getOrPut(name) { LongArray(2) }
        slot[0] += 1L
        slot[1] += entry.durationMicros
    }
    return totals
        .map { (name, slot) -> OperatorTotal(name, slot[0].toInt(), slot[1]) }
        .sortedByDescending { it.totalMicros }
}

internal fun summarizeByProvider(entries: List<ProfileEntry>): List<ProviderTotal> {
    val totals = LinkedHashMap<String, LongArray>()
    entries.filter { it.category == "Node" }.forEach { entry ->
        val name = entry.provider.ifEmpty { "-" }
        val slot = totals.getOrPut(name) { LongArray(2) }
        slot[0] += 1L
        slot[1] += entry.durationMicros
    }
    return totals
        .map { (name, slot) -> ProviderTotal(name, slot[0].toInt(), slot[1]) }
        .sortedByDescending { it.totalMicros }
}

internal fun summarizeMemory(entries: List<ProfileEntry>, limit: Int): List<MemoryTotal> {
    val totals = LinkedHashMap<String, LongArray>()
    entries.filter { it.category == "Node" }.forEach { entry ->
        val name = entry.operator.ifEmpty { entry.event.removeSuffix("_kernel_time") }
        val slot = totals.getOrPut(name) { LongArray(2) }
        slot[0] += entry.activationBytes
        slot[1] = maxOf(slot[1], entry.peakBytes)
    }
    return totals
        .map { (name, slot) -> MemoryTotal(name, slot[0], slot[1]) }
        .sortedByDescending { it.peakBytes }
        .take(limit)
}

internal fun summarizeSession(entries: List<ProfileEntry>): SessionTotals {
    val load = entries.filter { it.category != "Node" && it.event.startsWith("model_loading") }
    val init = entries.filter { it.category != "Node" && it.event == "session_initialization" }
    val runs = entries.filter { it.category != "Node" && it.event == "model_run" }
    return SessionTotals(
        loadMicros = load.sumOf { it.durationMicros },
        initMicros = init.sumOf { it.durationMicros },
        runCount = runs.size,
        runTotalMicros = runs.sumOf { it.durationMicros },
    )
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
        val args = event.optJSONObject("args")
        val scheduling = args?.optJSONObject("thread_scheduling_stats")?.optJSONObject("main_thread")
        raw.add(
            ProfileEntry(
                category = event.optString("cat"),
                event = event.optString("name"),
                operator = args?.optString("op_name").orEmpty(),
                tid = event.optInt("tid"),
                startMicros = event.optLong("ts"),
                durationMicros = event.optLong("dur"),
                depth = 0,
                parentIndex = -1,
                provider = args?.optString("provider").orEmpty(),
                nodeIndex = args?.optString("node_index")?.toIntOrNull() ?: -1,
                activationBytes = args?.optString("activation_size")?.toLongOrNull() ?: 0L,
                peakBytes = args?.optString("mem_in_use_peak")?.toLongOrNull() ?: 0L,
                requestedBytes = args?.optString("mem_bytes_requested_in_use")?.toLongOrNull() ?: 0L,
                inputShape = readShape(args, "input_type_shape"),
                outputShape = readShape(args, "output_type_shape"),
                core = scheduling?.optInt("core", -1) ?: -1,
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

private fun readShape(args: JSONObject?, key: String): String {
    val array = args?.optJSONArray(key) ?: return ""
    if (array.length() == 0) return ""
    val item = array.optJSONObject(0) ?: return ""
    val type = item.keys().asSequence().firstOrNull() ?: return ""
    val dims = item.optJSONArray(type) ?: return type
    val values = (0 until dims.length()).map { dims.optInt(it) }
    return type + " " + values.joinToString("x")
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

private const val MinCsvColumns = 8
