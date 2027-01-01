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

package westgerani.kestgmrany.sugarandsalt.data

import java.io.File

/**
 * A tiny protobuf reader for ONNX files. It only pulls the few fields the model
 * details UI needs: the graph input shape/dtype and the weight data types.
 * ORT drops the original graph when it writes .ort, so this only works on .onnx.
 */
object ModelGraph {

    enum class WeightDtype {
        Float32,
        Float16,
        BFloat16,
        Float8,
        Float4,
        Nf4,
        Int8,
        Uint8,
        Int4,
        Int3,
        Int2,
        Uint4,
        Int16,
        Uint16,
        Int32,
        Int64,
        Uint32,
        Uint64,
        Float64,
        Bool,
        String,
        Complex64,
        Complex128,
        Mixed,
        ;

        /**
         * How telling this dtype is when several share a graph. Lower values win, so a quantized
         * graph (int8 weights + float scale tensors) reports Int8, and a float graph that also
         * contains int64 shape constants reports Float32.
         */
        val priority: Int
            get() = when (this) {
                Float4, Nf4, Int4, Int3, Int2, Uint4 -> 0
                Float8 -> 1
                Int8, Uint8 -> 2
                Int16, Uint16 -> 3
                Float16, BFloat16 -> 4
                Float32 -> 5
                Float64 -> 6
                Int32, Int64, Uint32, Uint64 -> 7
                Bool, String -> 8
                Complex64, Complex128 -> 9
                Mixed -> 10
            }
    }

    data class InputInfo(
        val dtype: String,
        val channels: Int,
        val fixedSide: Int?,
        val dynamic: Boolean,
    )

    data class Info(
        val weights: WeightDtype?,
        val input: InputInfo?,
    )

    private const val MAX_INITIALIZERS = 4096
    private const val MAX_TENSOR_BYTES = 64L * 1024 * 1024

    fun inspect(file: File): Info? {
        if (!file.isFile || !file.name.endsWith(".onnx", ignoreCase = true)) return null
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return null
        if (bytes.size < 16) return null
        return runCatching { parse(bytes) }.getOrNull()
    }

    private fun parse(bytes: ByteArray): Info? {
        var weights: WeightDtype? = null
        var input: InputInfo? = null
        var i = 0
        while (i < bytes.size) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val end = (afterLen + len).toInt().coerceAtMost(bytes.size)
                    if (field == 7) { // ModelProto.graph
                        val g = parseGraph(bytes, afterLen, end)
                        if (g.second != null) input = g.second
                        if (g.first != null) weights = g.first
                    }
                    i = end
                }
                else -> return null
            }
            if (i < 0 || i > bytes.size) return null
        }
        return Info(weights, input)
    }

    /** Returns (weight dtype, input info). */
    private fun parseGraph(bytes: ByteArray, start: Int, end: Int): Pair<WeightDtype?, InputInfo?> {
        val counts = HashMap<WeightDtype, Int>()
        var input: InputInfo? = null
        var i = start
        var initializers = 0
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    when (field) {
                        5 -> { // initializer tensor
                            if (initializers < MAX_INITIALIZERS) {
                                val dtype = parseTensorDtype(bytes, afterLen, stop)
                                if (dtype != null) counts[dtype] = (counts[dtype] ?: 0) + 1
                                initializers++
                            }
                        }
                        1 -> { // node (NodeProto): Constant nodes carry the weights
                            if (initializers < MAX_INITIALIZERS) {
                                val dtype = parseConstantNode(bytes, afterLen, stop)
                                    ?: parsePackedQuantNode(bytes, afterLen, stop)
                                if (dtype != null) {
                                    counts[dtype] = (counts[dtype] ?: 0) + 1
                                    initializers++
                                }
                            }
                        }
                        11 -> { // input ValueInfoProto (first one is the model input)
                            if (input == null) input = parseInput(bytes, afterLen, stop)
                        }
                    }
                    i = stop
                }
                else -> return resolve(counts) to input
            }
        }
        return resolve(counts) to input
    }

    /**
     * A graph nearly always mixes dtypes (quantized weights plus float scale tensors, float
     * weights plus int64 shape constants), so pick the most telling bucket: the lowest priority
     * value wins, and inside that bucket the dtype that occurs most often wins.
     */
    private fun resolve(counts: Map<WeightDtype, Int>): WeightDtype? {
        if (counts.isEmpty()) return null
        var best: WeightDtype? = null
        var bestPriority = Int.MAX_VALUE
        var bestCount = -1
        for ((dtype, count) in counts) {
            val priority = dtype.priority
            if (priority < bestPriority || (priority == bestPriority && count > bestCount)) {
                best = dtype
                bestPriority = priority
                bestCount = count
            }
        }
        return best
    }

    /**
     * NodeProto: op_type (4), attribute (5). Constant stores its data in a value tensor
     * attribute (AttributeProto: name (1), tensor (5)). Returns the tensor dtype when the node is
     * a Constant with a value tensor, null otherwise.
     */
    private fun parseConstantNode(bytes: ByteArray, start: Int, end: Int): WeightDtype? {
        var i = start
        var op = ""
        var dtype: WeightDtype? = null
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    when (field) {
                        4 -> op = bytes.decodeToString(afterLen, stop)
                        5 -> if (dtype == null) dtype = parseConstantAttribute(bytes, afterLen, stop)
                    }
                    i = stop
                }
                else -> return null
            }
        }
        return if (op == "Constant") dtype else null
    }

    /**
     * Packed-quant MatMul ops store several low-bit weights per uint8 byte, so the tensor dtype
     * alone reads as Uint8 and hides the real precision. MatMulNBits carries a `bits` attribute
     * (2..8), MatMulBnb4 uses `quant_type` (0 = FP4, 1 = NF4).
     */
    private fun parsePackedQuantNode(bytes: ByteArray, start: Int, end: Int): WeightDtype? {
        var i = start
        var op = ""
        var bits = 0L
        var quantType = -1
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    when (field) {
                        4 -> op = bytes.decodeToString(afterLen, stop)
                        5 -> {
                            val name = attributeName(bytes, afterLen, stop)
                            if (name == "bits" || name == "quant_type") {
                                val value = attributeInt(bytes, afterLen, stop)
                                if (name == "bits") bits = value else quantType = value.toInt()
                            }
                        }
                    }
                    i = stop
                }
                else -> return null
            }
        }
        return when (op) {
            "MatMulNBits" -> when (bits) {
                2L -> WeightDtype.Int2
                3L -> WeightDtype.Int3
                4L -> WeightDtype.Int4
                in 5L..8L -> WeightDtype.Int8
                else -> null
            }
            "MatMulBnb4" -> if (quantType == 1) WeightDtype.Nf4 else WeightDtype.Float4
            else -> null
        }
    }

    /** AttributeProto: name (1). */
    private fun attributeName(bytes: ByteArray, start: Int, end: Int): String {
        var i = start
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    if (field == 1) return bytes.decodeToString(afterLen, stop)
                    i = stop
                }
                else -> return ""
            }
        }
        return ""
    }

    /** AttributeProto: i (3) int value. */
    private fun attributeInt(bytes: ByteArray, start: Int, end: Int): Long {
        var i = start
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> {
                    val (value, after) = varint(bytes, i)
                    i = after
                    if (field == 3) return value
                }
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    i = (afterLen + len).toInt().coerceAtMost(end)
                }
                else -> return 0L
            }
        }
        return 0L
    }

    /** AttributeProto: name (1), tensor value (5). */
    private fun parseConstantAttribute(bytes: ByteArray, start: Int, end: Int): WeightDtype? {
        var i = start
        var name = ""
        var tensorRange: IntRange? = null
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    when (field) {
                        1 -> name = bytes.decodeToString(afterLen, stop)
                        5 -> tensorRange = afterLen..stop
                    }
                    i = stop
                }
                else -> return null
            }
        }
        if (name != "value") return null
        val range = tensorRange ?: return null
        return parseTensorDtype(bytes, range.first, range.last)
    }

    /** TensorProto.data_type: 1 float32, 2 uint8, 3 int8, 10 float16, 16 bfloat16. */
    private fun parseTensorDtype(bytes: ByteArray, start: Int, end: Int): WeightDtype? {
        var i = start
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> {
                    val (value, after) = varint(bytes, i)
                    i = after
                    if (field == 2) {
                        return when (value.toInt()) {
                            1 -> WeightDtype.Float32
                            2 -> WeightDtype.Uint8
                            3 -> WeightDtype.Int8
                            4 -> WeightDtype.Uint16
                            5 -> WeightDtype.Int16
                            6 -> WeightDtype.Int32
                            7 -> WeightDtype.Int64
                            8 -> WeightDtype.String
                            9 -> WeightDtype.Bool
                            10 -> WeightDtype.Float16
                            11 -> WeightDtype.Float64
                            12 -> WeightDtype.Uint32
                            13 -> WeightDtype.Uint64
                            14 -> WeightDtype.Complex64
                            15 -> WeightDtype.Complex128
                            16 -> WeightDtype.BFloat16
                            17, 18, 19, 20 -> WeightDtype.Float8
                            21 -> WeightDtype.Uint4
                            22 -> WeightDtype.Int4
                            23 -> WeightDtype.Float4
                            else -> null
                        }
                    }
                }
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    i = (afterLen + len).toInt().coerceAtMost(end)
                }
                else -> break
            }
        }
        return null
    }

    /** ValueInfoProto: name (1), type (2) -> TypeProto.tensor_type (1) -> dtype (1) + shape (2). */
    private fun parseInput(bytes: ByteArray, start: Int, end: Int): InputInfo? {
        var typeRange: IntRange? = null
        var i = start
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    if (field == 2) typeRange = afterLen..stop
                    i = stop
                }
                else -> break
            }
        }
        val range = typeRange ?: return null
        var dtype = 1
        var dims = emptyList<Long>()
        // TypeProto: tensor_type (1) -> TypeProto.Tensor { elem_type (1), shape (2) }.
        i = range.first
        while (i < range.last + 1) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(range.last + 1)
                    if (field == 1) {
                        var j = afterLen
                        while (j < stop) {
                            val (tag2, next2) = varint(bytes, j)
                            val field2 = (tag2 ushr 3).toInt()
                            val wire2 = (tag2 and 7).toInt()
                            j = next2
                            when {
                                wire2 == 0 -> {
                                    val (value, after) = varint(bytes, j)
                                    j = after
                                    if (field2 == 1) dtype = value.toInt()
                                }
                                wire2 == 1 -> j += 8
                                wire2 == 5 -> j += 4
                                wire2 == 2 -> {
                                    val (len2, afterLen2) = varint(bytes, j)
                                    val stop2 = (afterLen2 + len2).toInt().coerceAtMost(stop)
                                    if (field2 == 2) dims = parseShape(bytes, afterLen2, stop2)
                                    j = stop2
                                }
                                else -> break
                            }
                        }
                    }
                    i = stop
                }
                else -> break
            }
        }
        return InputInfo(
            dtype = when (dtype) {
                10, 16 -> "float16"
                2, 3 -> "int8"
                else -> "float32"
            },
            channels = dims.getOrNull(1)?.toInt()?.takeIf { it > 0 } ?: 3,
            fixedSide = dims.getOrNull(2)?.takeIf { it > 0 }?.let { h ->
                dims.getOrNull(3)?.takeIf { it == h }?.toInt()
            },
            dynamic = dims.size >= 4 && dims.any { it <= 0 },
        )
    }

    /** TensorShapeProto: dim (1) -> Dimension (1) dim_value or (2) dim_param. */
    private fun parseShape(bytes: ByteArray, start: Int, end: Int): List<Long> {
        val dims = ArrayList<Long>(4)
        var i = start
        while (i < end && dims.size < 8) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> i = skipVarint(bytes, i)
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    if (field == 1) dims.add(parseDim(bytes, afterLen, stop))
                    i = stop
                }
                else -> break
            }
        }
        return dims
    }

    private fun parseDim(bytes: ByteArray, start: Int, end: Int): Long {
        var value = 0L
        var i = start
        while (i < end) {
            val (tag, next) = varint(bytes, i)
            val field = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            i = next
            when {
                wire == 0 -> {
                    val (v, after) = varint(bytes, i)
                    i = after
                    if (field == 1) value = v
                }
                wire == 1 -> i += 8
                wire == 5 -> i += 4
                wire == 2 -> {
                    val (len, afterLen) = varint(bytes, i)
                    val stop = (afterLen + len).toInt().coerceAtMost(end)
                    i = stop // dim_param: symbolic, treat as dynamic (0)
                }
                else -> break
            }
        }
        return value
    }

    private fun varint(bytes: ByteArray, start: Int): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var i = start
        while (i < bytes.size && shift < 64) {
            val b = bytes[i++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return result to i
            shift += 7
        }
        return result to i
    }

    private fun skipVarint(bytes: ByteArray, start: Int): Int = varint(bytes, start).second
}
