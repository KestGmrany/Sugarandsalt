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

package westgerani.kestgmrany.sugarandsalt.ui.segment

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.graphics.Bitmap
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import westgerani.kestgmrany.sugarandsalt.data.MattingSpec
import westgerani.kestgmrany.sugarandsalt.diagnostics.DiagLog
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleBackend
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleConfig
import westgerani.kestgmrany.sugarandsalt.upscale.onnx.buildOnnxSessionOptions
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

class SegmentModel(
    modelPath: String,
    private val spec: MattingSpec = MattingSpec(),
    private val config: UpscaleConfig = UpscaleConfig(),
    workDir: File? = null,
) : AutoCloseable {

    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val sessionOptions: OrtSession.SessionOptions = buildOnnxSessionOptions(
        config = config,
        modelPath = modelPath,
        workDir = workDir,
        // XNNPACK aborts inside createSession for the matting graphs, so matting only uses
        // NNAPI when it is selected and falls back to the CPU otherwise.
        backend = if (config.backend == UpscaleBackend.Nnapi) config.backend else UpscaleBackend.Cpu,
    )
    private val session: OrtSession = environment.createSession(modelPath, sessionOptions)
    private val inputName: String = session.inputNames.firstOrNull() ?: error("Model has no input node")
    private val outputNames: List<String> = session.outputNames.toList()
    private val outputName: String = outputNames.getOrNull(spec.output.coerceAtLeast(0)) ?: outputNames.firstOrNull()
        ?: error("Model has no output node")

    private val fixedSide: Int? = runCatching {
        val info = session.inputInfo[inputName]?.info as? TensorInfo ?: return@runCatching null
        val shape = info.shape ?: return@runCatching null
        val height = shape.getOrNull(2) ?: 0L
        val width = shape.getOrNull(3) ?: 0L
        if (height in 1..8192 && width in 1..8192 && height == width) height.toInt() else null
    }.getOrNull()

    init {
        // The matting graph cannot run on XNNPACK (its MaxPool nodes use ceil mode and dynamic
        // shapes), so it always stays on the CPU provider. Note it once per session for the log.
        if (config.backend == UpscaleBackend.Xnnpack) {
            DiagLog.event(
                "onnx",
                "matting model runs on the CPU provider (XNNPACK is not supported) " +
                    "model=${File(modelPath).name}",
            )
        }
    }

    suspend fun segment(source: Bitmap, onProgress: (Float) -> Unit = {}): SegmentSubject? =
        withContext(Dispatchers.Default) {
            val bitmap = if (source.config == Bitmap.Config.ARGB_8888) {
                source
            } else {
                source.copy(Bitmap.Config.ARGB_8888, false) ?: return@withContext null
            }
            val width = bitmap.width
            val height = bitmap.height
            if (width <= 1 || height <= 1) return@withContext null
            val side = spec.size.takeIf { it > 0 } ?: fixedSide ?: max(width, height).coerceIn(64, 1024)
            Log.d(
                "SegmentGl",
                "segment ${width}x$height side=$side input=$inputName outputs=$outputNames",
            )
            val scaled = if (width == side && height == side) {
                bitmap
            } else {
                Bitmap.createScaledBitmap(bitmap, side, side, true)
            }
            val pixels = IntArray(side * side)
            scaled.getPixels(pixels, 0, side, 0, 0, side, side)
            if (scaled !== bitmap) scaled.recycle()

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
            onProgress(0.25f)

            var flat = FloatArray(0)
            var maskWidth = 0
            var maskHeight = 0
            var channels = 1
            OnnxTensor.createTensor(
                environment,
                FloatBuffer.wrap(data),
                longArrayOf(1, 3, side.toLong(), side.toLong()),
            ).use { tensor ->
                session.run(mapOf(inputName to tensor)).use { result ->
                    val named = runCatching { result.get(outputName).orElse(null) }.getOrNull()
                    val value = named?.value ?: runCatching { result.get(0).value }.getOrNull()
                    val size = maskSize(value)
                    if (size > 0) {
                        flat = FloatArray(size)
                        fillMask(value, flat, 0)
                        val info = runCatching { named?.info as? TensorInfo }.getOrNull()
                        val shape = info?.shape
                        if (shape != null && shape.size >= 2) {
                            val dims = shape.map { if (it > 0) it.toInt() else 0 }
                            when (dims.size) {
                                4 -> {
                                    if (dims[1] in 1..8 && dims[2] >= 8 && dims[3] >= 8) {
                                        channels = dims[1]
                                        maskHeight = dims[2]
                                        maskWidth = dims[3]
                                    } else if (dims[3] in 1..8 && dims[1] >= 8 && dims[2] >= 8) {
                                        channels = dims[3]
                                        maskHeight = dims[1]
                                        maskWidth = dims[2]
                                    }
                                }
                                3 -> {
                                    channels = 1
                                    maskHeight = dims[1]
                                    maskWidth = dims[2]
                                }
                            }
                        }
                    }
                }
            }
            onProgress(0.65f)
            if (flat.isEmpty()) {
                Log.w("SegmentGl", "empty mask, output=$outputName")
                return@withContext null
            }

            if (maskWidth < 8 || maskHeight < 8) {
                channels = if (channels > 1 && flat.size % channels == 0) channels else 1
                val pixelsPerChannel = flat.size / channels
                val detected = sqrt(pixelsPerChannel.toFloat()).roundToInt().coerceAtLeast(1)
                maskWidth = detected
                maskHeight = detected
            }
            if (flat.size < maskWidth * maskHeight * channels) return@withContext null

            val channel = when {
                channels >= 4 -> channels - 1
                channels > 1 -> 0
                else -> 0
            }
            val channelOffset = channel * maskWidth * maskHeight
            var minValue = Float.MAX_VALUE
            var maxValue = -Float.MAX_VALUE
            for (i in 0 until maskWidth * maskHeight) {
                val value = flat[channelOffset + i]
                if (value < minValue) minValue = value
                if (value > maxValue) maxValue = value
            }
            val span = (maxValue - minValue).takeIf { it > 1e-6f } ?: 1f

            val alphaBytes = ByteArray(width * height)
            val maskRowScale = maskHeight.toFloat() / height
            val maskColScale = maskWidth.toFloat() / width
            for (y in 0 until height) {
                val sourceY = ((y + 0.5f) * maskRowScale - 0.5f).coerceIn(0f, maskHeight - 1.001f)
                val y0 = sourceY.toInt()
                val y1 = min(y0 + 1, maskHeight - 1)
                val fy = sourceY - y0
                for (x in 0 until width) {
                    val sourceX = ((x + 0.5f) * maskColScale - 0.5f).coerceIn(0f, maskWidth - 1.001f)
                    val x0 = sourceX.toInt()
                    val x1 = min(x0 + 1, maskWidth - 1)
                    val fx = sourceX - x0
                    val top = flat[channelOffset + y0 * maskWidth + x0] * (1f - fx) +
                        flat[channelOffset + y0 * maskWidth + x1] * fx
                    val bottom = flat[channelOffset + y1 * maskWidth + x0] * (1f - fx) +
                        flat[channelOffset + y1 * maskWidth + x1] * fx
                    var value = (top * (1f - fy) + bottom * fy)
                    value = (value - minValue) / span
                    if (spec.invert) value = 1f - value
                    val alpha = (value.coerceIn(0f, 1f) * 255f).roundToInt()
                    alphaBytes[y * width + x] = alpha.toByte()
                }
            }
            onProgress(0.8f)

            val pixelsOut = IntArray(width * height)
            bitmap.getPixels(pixelsOut, 0, width, 0, 0, width, height)
            for (index in pixelsOut.indices) {
                val color = pixelsOut[index]
                val sourceAlpha = (color ushr 24) and 0xFF
                val alpha = alphaBytes[index].toInt() and 0xFF
                val merged = (alpha * sourceAlpha + 127) / 255
                pixelsOut[index] = (color and 0x00FFFFFF) or (merged shl 24)
            }
            val subject = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            subject.setPixels(pixelsOut, 0, width, 0, 0, width, height)

            val box = SegmentOutline.bounds(alphaBytes, width, height) ?: run {
                subject.recycle()
                return@withContext null
            }

            val traceScale = min(1f, 768f / max(width, height))
            val traceWidth = max(3, (width * traceScale).roundToInt())
            val traceHeight = max(3, (height * traceScale).roundToInt())
            val traceAlpha = if (traceWidth == width && traceHeight == height) {
                alphaBytes
            } else {
                val resized = Bitmap.createBitmap(traceWidth, traceHeight, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(resized)
                val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(
                    subject,
                    android.graphics.Rect(0, 0, width, height),
                    android.graphics.Rect(0, 0, traceWidth, traceHeight),
                    paint,
                )
                val tracePixels = IntArray(traceWidth * traceHeight)
                resized.getPixels(tracePixels, 0, traceWidth, 0, 0, traceWidth, traceHeight)
                resized.recycle()
                ByteArray(tracePixels.size) { index -> ((tracePixels[index] ushr 24) and 0xFF).toByte() }
            }

            val scaleX = width.toFloat() / traceWidth
            val scaleY = height.toFloat() / traceHeight
            val rings = run {
                var raw = SegmentOutline.contours(traceAlpha, traceWidth, traceHeight)
                if (raw.isEmpty()) {
                    raw = SegmentOutline.contours(traceAlpha, traceWidth, traceHeight, 64)
                }
                var result = SegmentOutline.normalize(raw, scaleX, scaleY, max(width, height) * 0.02f)
                if (result.isEmpty()) {
                    result = SegmentOutline.normalize(raw, scaleX, scaleY, max(width, height) * 0.004f)
                }
                result
            }
            Log.d(
                "SegmentGl",
                "mask=${maskWidth}x$maskHeight ch=$channels output=$outputName rings=${rings.size}",
            )
            onProgress(1f)
            if (rings.isEmpty()) {
                Log.w("SegmentGl", "no contours")
                subject.recycle()
                return@withContext null
            }
            SegmentSubject(bitmap = subject, contours = rings, box = box)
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
        is java.nio.FloatBuffer -> value.remaining()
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
        is java.nio.FloatBuffer -> {
            val count = value.remaining()
            val base = value.position()
            for (index in 0 until count) {
                target[offset + index] = value.get(base + index)
            }
            count
        }
        is Array<*> -> {
            var written = 0
            value.forEach { written += fillMask(it, target, offset + written) }
            written
        }
        else -> 0
    }
}
