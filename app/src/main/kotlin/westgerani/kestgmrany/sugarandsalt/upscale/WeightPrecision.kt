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

package westgerani.kestgmrany.sugarandsalt.upscale

import java.io.File
import westgerani.kestgmrany.sugarandsalt.data.ModelGraph

object WeightPrecision {

    const val Fp32 = "fp32"

    const val Fp16 = "fp16"

    const val Int8 = "int8"

    /** Everything else the graph reader can see (bfloat16, fp8, int4, ...). */
    const val BFloat16 = "bf16"

    const val Float8 = "fp8"

    const val Float4 = "fp4"

    const val Nf4 = "nf4"

    const val Uint8 = "uint8"

    const val Int16 = "int16"

    const val Uint16 = "uint16"

    const val Int4 = "int4"

    const val Int3 = "int3"

    const val Int2 = "int2"

    const val Uint4 = "uint4"

    const val Int32 = "int32"

    const val Int64 = "int64"

    const val Uint32 = "uint32"

    const val Uint64 = "uint64"

    const val Fp64 = "fp64"

    const val Bool = "bool"

    const val String = "string"

    const val Complex64 = "complex64"

    const val Complex128 = "complex128"

    private const val ScanLimit = 4L * 1024L * 1024L

    private val OnnxQuantizedOps = listOf(
        "QuantizeLinear",
        "DequantizeLinear",
        "ConvInteger",
        "MatMulInteger",
    )

    fun normalize(value: String?): String? = when (value?.trim()?.lowercase()) {
        "fp32", "float32", "f32", "float" -> Fp32
        "fp16", "float16", "f16", "half", "fp16s" -> Fp16
        "int8", "i8", "qint8", "quantized" -> Int8
        "uint8", "u8" -> Uint8
        "bf16", "bfloat16" -> BFloat16
        "fp8", "float8", "float8e4m3fn", "float8e4m3fnuz", "float8e5m2", "float8e5m2fnuz" -> Float8
        "fp4", "float4", "float4e2m1" -> Float4
        "nf4", "normalfloat4" -> Nf4
        "int4", "i4" -> Int4
        "int3", "i3" -> Int3
        "int2", "i2" -> Int2
        "uint4", "u4" -> Uint4
        "int16", "i16" -> Int16
        "uint16", "u16" -> Uint16
        "int32", "i32" -> Int32
        "int64", "i64" -> Int64
        "uint32", "u32" -> Uint32
        "uint64", "u64" -> Uint64
        "fp64", "float64", "f64", "double" -> Fp64
        "bool", "boolean" -> Bool
        "string", "str" -> String
        "complex64" -> Complex64
        "complex128" -> Complex128
        else -> null
    }

    fun label(value: String): String = value.uppercase()

    private val cache = HashMap<String, String>()

    fun detect(modelFile: File): String? {
        val key = modelFile.absolutePath + "|" + modelFile.length() + "|" + modelFile.lastModified()
        synchronized(cache) {
            cache[key]?.let { return it.ifEmpty { null } }
        }
        val value = detectOnnx(modelFile)
        synchronized(cache) {
            cache[key] = value.orEmpty()
        }
        return value
    }

    private fun detectOnnx(modelFile: File): String? {
        // A real ONNX graph carries the weight data types in its initializers.
        if (modelFile.name.endsWith(".onnx", ignoreCase = true)) {
            val info = ModelGraph.inspect(modelFile) ?: return null
            return when (val weights = info.weights) {
                ModelGraph.WeightDtype.Float32 -> Fp32
                ModelGraph.WeightDtype.Float16 -> Fp16
                ModelGraph.WeightDtype.BFloat16 -> BFloat16
                ModelGraph.WeightDtype.Float8 -> Float8
                ModelGraph.WeightDtype.Float4 -> Float4
                ModelGraph.WeightDtype.Nf4 -> Nf4
                ModelGraph.WeightDtype.Int8 -> Int8
                ModelGraph.WeightDtype.Uint8 -> Uint8
                ModelGraph.WeightDtype.Int4 -> Int4
                ModelGraph.WeightDtype.Int3 -> Int3
                ModelGraph.WeightDtype.Int2 -> Int2
                ModelGraph.WeightDtype.Uint4 -> Uint4
                ModelGraph.WeightDtype.Int16 -> Int16
                ModelGraph.WeightDtype.Uint16 -> Uint16
                ModelGraph.WeightDtype.Int32 -> Int32
                ModelGraph.WeightDtype.Int64 -> Int64
                ModelGraph.WeightDtype.Uint32 -> Uint32
                ModelGraph.WeightDtype.Uint64 -> Uint64
                ModelGraph.WeightDtype.Float64 -> Fp64
                ModelGraph.WeightDtype.Bool -> Bool
                ModelGraph.WeightDtype.String -> String
                ModelGraph.WeightDtype.Complex64 -> Complex64
                ModelGraph.WeightDtype.Complex128 -> Complex128
                ModelGraph.WeightDtype.Mixed -> null
                null -> fallbackScan(modelFile)
            }
        }
        // .ort is an optimized blob: the graph is gone, so only the keyword scan is left.
        return fallbackScan(modelFile)
    }

    private fun fallbackScan(modelFile: File): String? = runCatching {
        val length = modelFile.length()
        if (length <= 0L) return@runCatching null
        val size = minOf(length, ScanLimit).toInt()
        val buffer = ByteArray(size)
        modelFile.inputStream().use { input ->
            var read = 0
            while (read < size) {
                val count = input.read(buffer, read, size - read)
                if (count <= 0) break
                read += count
            }
        }
        val text = String(buffer, Charsets.ISO_8859_1)
        if (OnnxQuantizedOps.any { text.contains(it) }) Int8 else null
    }.getOrNull()
}
