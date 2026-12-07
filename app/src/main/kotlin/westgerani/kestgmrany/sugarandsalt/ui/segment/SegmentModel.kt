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

import android.graphics.Bitmap
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import westgerani.kestgmrany.sugarandsalt.data.MattingSpec
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnBridge
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnOptions
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

class SegmentModel(
    paramFile: File,
    weightsFile: File,
    private val spec: MattingSpec = MattingSpec(),
    private val options: NcnnOptions = NcnnOptions(),
) : AutoCloseable {

    init {
        NcnnBridge.setCpuPowersave(options.cpuPowersave)
    }

    private val handle: Long = NcnnBridge.create(
        paramFile.absolutePath,
        weightsFile.absolutePath,
        options.encode(),
    )

    init {
        if (handle == 0L) {
            error("NCNN matting model failed to load (param/bin mismatch or unsupported version)")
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
            val side = spec.size.takeIf { it > 0 } ?: max(width, height).coerceIn(64, 1024)
            Log.d("SegmentGl", "segment ${width}x$height side=$side")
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

            val flat = NcnnBridge.upscale(handle, data, side, side) ?: FloatArray(0)
            var channels = 1
            var maskWidth = 0
            var maskHeight = 0
            for (candidate in 1..4) {
                if (flat.size % candidate != 0) continue
                val perChannel = flat.size / candidate
                val detected = sqrt(perChannel.toFloat()).roundToInt()
                if (detected > 0 && detected * detected == perChannel) {
                    channels = candidate
                    maskWidth = detected
                    maskHeight = detected
                    break
                }
            }
            onProgress(0.65f)
            if (flat.isEmpty()) {
                Log.w("SegmentGl", "empty mask")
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
        NcnnBridge.release(handle)
    }

    private fun triple(values: List<Float>, fallback: Float): FloatArray = FloatArray(3) { index ->
        val value = values.getOrNull(index) ?: fallback
        if (fallback == 1f && value == 0f) 1f else value
    }
}
