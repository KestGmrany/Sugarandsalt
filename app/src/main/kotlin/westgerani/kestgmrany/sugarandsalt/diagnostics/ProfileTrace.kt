package westgerani.kestgmrany.sugarandsalt.diagnostics

import org.json.JSONObject
import java.io.File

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
    val events = try {
        JSONObject(content).optJSONArray("traceEvents")
    } catch (_: Throwable) {
        null
    } ?: return emptyList()
    val totals = LinkedHashMap<String, LongArray>()
    for (index in 0 until events.length()) {
        val event = events.optJSONObject(index) ?: continue
        if (event.optString("ph") != "X") continue
        val name = event.optString("name")
        if (name.isEmpty()) continue
        val slot = totals.getOrPut(name) { LongArray(2) }
        slot[0] += 1L
        slot[1] += event.optLong("dur")
    }
    return totals
        .map { (name, slot) -> ProfileOperator(name, slot[0].toInt(), slot[1]) }
        .sortedByDescending { it.totalMicros }
}
