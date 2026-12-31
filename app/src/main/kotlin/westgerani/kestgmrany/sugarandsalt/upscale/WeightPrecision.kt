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
        "int8", "i8", "uint8", "qint8", "quantized" -> Int8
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
            return when (info.weights) {
                ModelGraph.WeightDtype.Float32 -> Fp32
                ModelGraph.WeightDtype.Float16 -> Fp16
                ModelGraph.WeightDtype.Int8 -> Int8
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
