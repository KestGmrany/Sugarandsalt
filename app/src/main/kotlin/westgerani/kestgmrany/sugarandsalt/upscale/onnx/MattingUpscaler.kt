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

package westgerani.kestgmrany.sugarandsalt.upscale.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import westgerani.kestgmrany.sugarandsalt.data.MattingSpec
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleBackend
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleConfig
import westgerani.kestgmrany.sugarandsalt.upscale.Upscaler

class MattingUpscaler(
    modelPath: String,
    private val spec: MattingSpec = MattingSpec(),
    private val config: UpscaleConfig = UpscaleConfig(),
    workDir: File? = null,
) : Upscaler {

    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val sessionOptions: OrtSession.SessionOptions = buildOnnxSessionOptions(
        config = config,
        modelPath = modelPath,
        workDir = workDir,
        backend = if (config.backend == UpscaleBackend.Nnapi) config.backend else UpscaleBackend.Cpu,
    )
    private val session: OrtSession = environment.createSession(modelPath, sessionOptions)
    private val inputName: String = session.inputNames.firstOrNull() ?: error("Model has no input node")

    private val fixedSide: Int? = runCatching {
        val info = session.inputInfo[inputName]?.info as? TensorInfo ?: return@runCatching null
        val shape = info.shape ?: return@runCatching null
        val height = shape.getOrNull(2) ?: 0L
        val width = shape.getOrNull(3) ?: 0L
        if (height > 0 && width > 0 && height == width) height.toInt() else null
    }.getOrNull()

    override val scale: Int = 1

    override suspend fun upscale(source: Bitmap, onProgress: (Float) -> Unit): Bitmap =
        withContext(Dispatchers.Default) {
            val bitmap = if (source.config == Bitmap.Config.ARGB_8888) {
                source
            } else {
                source.copy(Bitmap.Config.ARGB_8888, false)
            }
            val width = bitmap.width
            val height = bitmap.height
            val side = spec.size.takeIf { it > 0 }
                ?: fixedSide
                ?: max(width, height).coerceIn(64, 1024)
            val scaled = if (width == side && height == side) {
                bitmap
            } else {
                Bitmap.createScaledBitmap(bitmap, side, side, true)
            }
            val pixels = IntArray(side * side)
            scaled.getPixels(pixels, 0, side, 0, 0, side, side)
            if (scaled !== bitmap) scaled.recycle()
            onProgress(0.15f)

            val plane = side * side
            val data = FloatArray(plane * 3)
            val mean = triple(spec.mean, 0f)
            val std = triple(spec.std, 1f)
            for (index in 0 until plane) {
                val color = pixels[index]
                val red = ((color shr 16) and 0xFF) / 255f
                val green = ((color shr 8) and 0xFF) / 255f
                val blue = (color and 0xFF) / 255f
                data[index] = (red - mean[0]) / std[0]
                data[plane + index] = (green - mean[1]) / std[1]
                data[plane * 2 + index] = (blue - mean[2]) / std[2]
            }
            onProgress(0.3f)

            var mask = FloatArray(0)
            OnnxTensor.createTensor(
                environment,
                FloatBuffer.wrap(data),
                longArrayOf(1, 3, side.toLong(), side.toLong()),
            ).use { tensor ->
                session.run(mapOf(inputName to tensor)).use { result ->
                    val value = runCatching { result.get(spec.output.coerceAtLeast(0)).value }.getOrNull()
                        ?: runCatching { result.get(0).value }.getOrNull()
                    val size = maskSize(value)
                    if (size > 0) {
                        mask = FloatArray(size)
                        fillMask(value, mask, 0)
                    }
                }
            }
            onProgress(0.7f)
            if (mask.isEmpty()) return@withContext bitmap

            val maskSide = sqrt(mask.size.toFloat()).roundToInt().coerceAtLeast(1)
            var minValue = Float.MAX_VALUE
            var maxValue = -Float.MAX_VALUE
            mask.forEach { value ->
                if (value < minValue) minValue = value
                if (value > maxValue) maxValue = value
            }
            val span = (maxValue - minValue).takeIf { it > 1e-6f } ?: 1f

            val output = IntArray(width * height)
            bitmap.getPixels(output, 0, width, 0, 0, width, height)
            for (y in 0 until height) {
                val maskY = (y * maskSide / height).coerceIn(0, maskSide - 1)
                for (x in 0 until width) {
                    val maskX = (x * maskSide / width).coerceIn(0, maskSide - 1)
                    var alpha = (mask[maskY * maskSide + maskX] - minValue) / span
                    if (spec.invert) alpha = 1f - alpha
                    val value = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
                    val color = output[y * width + x]
                    output[y * width + x] = (color and 0x00FFFFFF) or (value shl 24)
                }
            }
            val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            result.setPixels(output, 0, width, 0, 0, width, height)
            onProgress(1f)
            result
        }

    override fun close() {
        try {
            session.close()
        } catch (_: Throwable) {
        }
        try {
            sessionOptions.close()
        } catch (_: Throwable) {
        }
    }

    private fun triple(values: List<Float>, fallback: Float): FloatArray = FloatArray(3) { index ->
        val value = values.getOrNull(index) ?: fallback
        if (fallback == 1f && value == 0f) 1f else value
    }

    private fun maskSize(value: Any?): Int = when (value) {
        is FloatArray -> value.size
        is Array<*> -> {
            var total = 0
            value.forEach { total += maskSize(it) }
            total
        }
        else -> 0
    }

    private fun fillMask(value: Any?, target: FloatArray, offset: Int): Int = when (value) {
        is FloatArray -> {
            value.copyInto(target, offset)
            value.size
        }
        is Array<*> -> {
            var written = 0
            value.forEach { written += fillMask(it, target, offset + written) }
            written
        }
        else -> 0
    }
}
