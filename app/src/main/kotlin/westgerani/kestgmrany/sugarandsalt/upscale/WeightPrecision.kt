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

object WeightPrecision {

    const val Fp32 = "fp32"

    const val Fp16 = "fp16"

    const val Int8 = "int8"

    fun normalize(value: String?): String? = when (value?.trim()?.lowercase()) {
        "fp32", "float32", "f32", "float" -> Fp32
        "fp16", "float16", "f16", "half", "fp16s" -> Fp16
        "int8", "i8", "uint8", "qint8", "quantized" -> Int8
        else -> null
    }

    fun label(value: String): String = value.uppercase()

    private val cache = HashMap<String, String>()

    fun detect(paramFile: File): String? {
        val key = paramFile.absolutePath + "|" + paramFile.length() + "|" + paramFile.lastModified()
        synchronized(cache) {
            cache[key]?.let { return it.ifEmpty { null } }
        }
        val value = detectNcnn(paramFile)
        synchronized(cache) {
            cache[key] = value.orEmpty()
        }
        return value
    }

    private fun detectNcnn(paramFile: File): String? = runCatching {
        if (paramFile.readText().contains("int8_scale_term")) Int8 else null
    }.getOrNull()
}
