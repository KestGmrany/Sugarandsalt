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

internal fun writeProfileCsv(target: File, entries: List<ProfileEntry>): File {
    val builder = StringBuilder()
    builder.append(
        // Column order must stay in sync with the reader; new fields are only ever
        // appended so that CSVs written by older builds still parse.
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

private fun readEvents(file: File): JSONArray? {
    val content = try {
        file.readText()
    } catch (_: Throwable) {
        return null
    }
    // ORT writes the trace as a bare JSON array of events; the object form with a
    // "traceEvents" member is only kept as a fallback for other producers.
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
    // Rebuild the call tree: while walking the events of one thread in start order, keep a
    // stack of still-running parents. Anything that ended before the current start time is
    // popped, so the remaining stack size is the nesting depth and its top is the parent.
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

// ORT encodes shapes as [{"float":[1,3,256,256]}]; flatten that to "float 1x3x256x256".
private fun readShape(args: JSONObject?, key: String): String {
    val array = args?.optJSONArray(key) ?: return ""
    if (array.length() == 0) return ""
    val item = array.optJSONObject(0) ?: return ""
    val type = item.keys().asSequence().firstOrNull() ?: return ""
    val dims = item.optJSONArray(type) ?: return type
    val values = (0 until dims.length()).map { dims.optInt(it) }
    return type + " " + values.joinToString("x")
}

private fun escapeCsv(value: String): String {
    val flat = value.replace('\n', ' ').replace('\r', ' ')
    return if (flat.contains(',') || flat.contains('"')) {
        "\"" + flat.replace("\"", "\"\"") + "\""
    } else {
        flat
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

