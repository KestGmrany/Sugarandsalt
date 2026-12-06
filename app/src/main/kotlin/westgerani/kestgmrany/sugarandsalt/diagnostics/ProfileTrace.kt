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
    val arenaHeldBytes: Long,
    val arenaHeldDeltaBytes: Long,
    val inUseBytes: Long,
    val inUseDeltaBytes: Long,
    val requestedDeltaBytes: Long,
    val outputBytes: Long,
    val parameterBytes: Long,
    val pool: String,
    val subThreads: Int,
    val subRuns: Int,
    val wait: Int,
    val waitRevoke: Int,
    val blockSize: Int,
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
    val runMinMicros: Long,
    val runMaxMicros: Long,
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
                arenaHeldBytes = fields.longAt(16),
                arenaHeldDeltaBytes = fields.longAt(17),
                inUseBytes = fields.longAt(18),
                inUseDeltaBytes = fields.longAt(19),
                requestedDeltaBytes = fields.longAt(20),
                outputBytes = fields.longAt(21),
                parameterBytes = fields.longAt(22),
                pool = fields.getOrElse(23) { "" },
                subThreads = fields.getOrElse(24) { "0" }.toIntOrNull() ?: 0,
                subRuns = fields.getOrElse(25) { "0" }.toIntOrNull() ?: 0,
                wait = fields.getOrElse(26) { "0" }.toIntOrNull() ?: 0,
                waitRevoke = fields.getOrElse(27) { "0" }.toIntOrNull() ?: 0,
                blockSize = fields.getOrElse(28) { "0" }.toIntOrNull() ?: 0,
            ),
        )
    }
    return entries
}

internal fun writeProfileCsv(target: File, entries: List<ProfileEntry>): File {
    val builder = StringBuilder()
    builder.append(
        "category,event,operator,tid,ts_us,dur_us,depth,parent," +
            "provider,node_index,activation_bytes,peak_bytes,requested_bytes,input_shape,output_shape,core," +
            "arena_held,arena_held_delta,in_use_bytes,in_use_delta,requested_delta,output_bytes,parameter_bytes," +
            "pool,sub_threads,sub_runs,wait,wait_revoke,block_size\n",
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
            .append(entry.core).append(',')
            .append(entry.arenaHeldBytes).append(',')
            .append(entry.arenaHeldDeltaBytes).append(',')
            .append(entry.inUseBytes).append(',')
            .append(entry.inUseDeltaBytes).append(',')
            .append(entry.requestedDeltaBytes).append(',')
            .append(entry.outputBytes).append(',')
            .append(entry.parameterBytes).append(',')
            .append(escapeCsv(entry.pool)).append(',')
            .append(entry.subThreads).append(',')
            .append(entry.subRuns).append(',')
            .append(entry.wait).append(',')
            .append(entry.waitRevoke).append(',')
            .append(entry.blockSize).append('\n')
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
    val durations = runs.map { it.durationMicros }
    return SessionTotals(
        loadMicros = load.sumOf { it.durationMicros },
        initMicros = init.sumOf { it.durationMicros },
        runCount = runs.size,
        runTotalMicros = durations.sum(),
        runMinMicros = durations.minOrNull() ?: 0L,
        runMaxMicros = durations.maxOrNull() ?: 0L,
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
                arenaHeldBytes = args?.optString("mem_arena_held")?.toLongOrNull() ?: 0L,
                arenaHeldDeltaBytes = args?.optString("mem_arena_held_delta")?.toLongOrNull() ?: 0L,
                inUseBytes = args?.optString("mem_bytes_in_use")?.toLongOrNull() ?: 0L,
                inUseDeltaBytes = args?.optString("mem_in_use_delta")?.toLongOrNull() ?: 0L,
                requestedDeltaBytes = args?.optString("mem_requested_in_use_delta")?.toLongOrNull() ?: 0L,
                outputBytes = args?.optString("output_size")?.toLongOrNull() ?: 0L,
                parameterBytes = args?.optString("parameter_size")?.toLongOrNull() ?: 0L,
                pool = scheduling?.optString("thread_pool_name").orEmpty(),
                subThreads = args?.optJSONObject("thread_scheduling_stats")
                    ?.optJSONObject("sub_threads")?.length() ?: 0,
                subRuns = subRuns(args),
                wait = scheduling?.optInt("Wait", 0) ?: 0,
                waitRevoke = scheduling?.optInt("WaitRevoke", 0) ?: 0,
                blockSize = blockSize(scheduling),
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

private fun List<String>.longAt(index: Int): Long =
    getOrElse(index) { "0" }.toLongOrNull() ?: 0L

internal fun summarizeRuns(entries: List<ProfileEntry>): List<Long> =
    entries.filter { it.category != "Node" && it.event == "model_run" }.map { it.durationMicros }

internal fun readSessionConfig(file: File): List<Pair<String, String>> {
    if (!file.exists()) return emptyList()
    val lines = try {
        file.readLines()
    } catch (_: Throwable) {
        return emptyList()
    }
    return lines.mapNotNull { line ->
        val index = line.indexOf('=')
        if (index <= 0) return@mapNotNull null
        line.substring(0, index) to line.substring(index + 1)
    }
}

private fun subRuns(args: JSONObject?): Int {
    val threads = args?.optJSONObject("thread_scheduling_stats")
        ?.optJSONObject("sub_threads") ?: return 0
    var total = 0
    val keys = threads.keys()
    while (keys.hasNext()) {
        val item = threads.optJSONObject(keys.next()) ?: continue
        total += item.optInt("num_run", 0)
    }
    return total
}

private fun blockSize(scheduling: JSONObject?): Int {
    val blocks = scheduling?.optJSONArray("block_size") ?: return 0
    var total = 0
    for (index in 0 until blocks.length()) {
        total += blocks.optInt(index, 0)
    }
    return total
}

