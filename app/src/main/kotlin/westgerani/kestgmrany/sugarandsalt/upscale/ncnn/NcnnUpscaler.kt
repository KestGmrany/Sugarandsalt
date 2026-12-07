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

package westgerani.kestgmrany.sugarandsalt.upscale.ncnn

import android.graphics.Bitmap
import android.graphics.Canvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import westgerani.kestgmrany.sugarandsalt.upscale.Upscaler

class NcnnUpscaler(
    paramFile: File,
    weightsFile: File,
    private val options: NcnnOptions = NcnnOptions(),
    override val scale: Int = 4,
) : Upscaler {

    init {
        NcnnBridge.setCpuPowersave(options.cpuPowersave)
    }

    private var handle: Long = NcnnBridge.create(
        paramFile.absolutePath,
        weightsFile.absolutePath,
        options.encode(),
    )

    init {
        if (handle == 0L) {
            error("NCNN model failed to load (param/bin mismatch or unsupported version)")
        }
    }

    override suspend fun upscale(source: Bitmap, onProgress: (Float) -> Unit): Bitmap =
        withContext(Dispatchers.Default) {
            val bitmap = if (source.config == Bitmap.Config.ARGB_8888) {
                source
            } else {
                source.copy(Bitmap.Config.ARGB_8888, false)
            }
            val width = bitmap.width
            val height = bitmap.height
            val tileSize = options.tileSize.coerceIn(32, 1024)
            val overlap = options.tileOverlap.coerceIn(0, tileSize / 4)
            // Tiles advance by `step` while each one reads `overlap` extra pixels on every
            // pixels per side and clamp at the image edges so seams are covered twice.
            val step = (tileSize - overlap * 2).coerceAtLeast(16)
            val columns = (width + step - 1) / step
            val rows = (height + step - 1) / step
            val total = (columns * rows).coerceAtLeast(1)

            val output = Bitmap.createBitmap(width * scale, height * scale, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            var finished = 0

            for (row in 0 until rows) {
                for (column in 0 until columns) {
                    ensureActive()
                    val x = column * step
                    val y = row * step
                    val left = (x - overlap).coerceAtLeast(0)
                    val top = (y - overlap).coerceAtLeast(0)
                    val right = (x + tileSize - overlap).coerceAtMost(width)
                    val bottom = (y + tileSize - overlap).coerceAtMost(height)
                    val tileWidth = right - left
                    val tileHeight = bottom - top
                    if (tileWidth <= 0 || tileHeight <= 0) continue

                    val pixels = IntArray(tileWidth * tileHeight)
                    bitmap.getPixels(pixels, 0, tileWidth, left, top, tileWidth, tileHeight)

                    val result = NcnnBridge.upscale(
                        handle,
                        pixelsToFloatArray(pixels),
                        tileWidth,
                        tileHeight,
                    ) ?: error("NCNN inference failed")

                    val outWidth = tileWidth * scale
                    val outHeight = tileHeight * scale
                    val tileBitmap = floatArrayToBitmap(result, outWidth, outHeight)
                    canvas.drawBitmap(
                        tileBitmap,
                        (left * scale).toFloat(),
                        (top * scale).toFloat(),
                        null,
                    )
                    tileBitmap.recycle()

                    finished++
                    onProgress(finished.toFloat() / total)
                }
            }
            output
        }

    override fun close() {
        if (handle != 0L) {
            NcnnBridge.release(handle)
            handle = 0L
        }
    }

    private fun pixelsToFloatArray(pixels: IntArray): FloatArray {
        val count = pixels.size
        val values = FloatArray(count * 3)
        for (index in 0 until count) {
            val color = pixels[index]
            values[index] = ((color shr 16) and 0xFF) / 255f
            values[count + index] = ((color shr 8) and 0xFF) / 255f
            values[count * 2 + index] = (color and 0xFF) / 255f
        }
        return values
    }

    private fun floatArrayToBitmap(values: FloatArray, width: Int, height: Int): Bitmap {
        val count = width * height
        val pixels = IntArray(count)
        for (index in 0 until count) {
            val red = (values[index] * 255f + 0.5f).toInt().coerceIn(0, 255)
            val green = (values[count + index] * 255f + 0.5f).toInt().coerceIn(0, 255)
            val blue = (values[count * 2 + index] * 255f + 0.5f).toInt().coerceIn(0, 255)
            pixels[index] = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    companion object {
        fun probe(paramFile: File, weightsFile: File, threads: Int): Boolean {
            val handle = NcnnBridge.create(
                paramFile.absolutePath,
                weightsFile.absolutePath,
                NcnnOptions(threads = threads, vulkan = false).encode(),
            )
            if (handle == 0L) return false
            NcnnBridge.release(handle)
            return true
        }

        fun gpuDevices(): List<String> = runCatching {
            val count = NcnnBridge.gpuCount()
            (0 until count).map { index ->
                NcnnBridge.gpuName(index).ifEmpty { "GPU $index" }
            }
        }.getOrDefault(emptyList())

        fun gpuCapabilities(index: Int): GpuCapabilities = runCatching {
            val flags = NcnnBridge.gpuFeatures(index)
            GpuCapabilities(
                fp16Packed = flags.getOrElse(0) { false },
                fp16Storage = flags.getOrElse(1) { false },
                fp16Arithmetic = flags.getOrElse(2) { false },
                fp16Uniform = flags.getOrElse(3) { false },
                int8Packed = flags.getOrElse(4) { false },
                int8Storage = flags.getOrElse(5) { false },
                int8Arithmetic = flags.getOrElse(6) { false },
                int8Uniform = flags.getOrElse(7) { false },
                int16Packed = flags.getOrElse(8) { false },
                int16Storage = flags.getOrElse(9) { false },
                bf16Packed = flags.getOrElse(10) { false },
                bf16Storage = flags.getOrElse(11) { false },
                cooperativeMatrix = flags.getOrElse(12) { false },
                subgroupOps = flags.getOrElse(13) { false },
            )
        }.getOrDefault(GpuCapabilities())

        fun cpuCores(): CpuCores = runCatching {
            val values = NcnnBridge.cpuCoreCounts()
            CpuCores(
                total = values.getOrElse(0) { 0 },
                big = values.getOrElse(1) { 0 },
                little = values.getOrElse(2) { 0 },
            )
        }.getOrDefault(CpuCores(0, 0, 0))
    }

    data class GpuCapabilities(
        val fp16Packed: Boolean = false,
        val fp16Storage: Boolean = false,
        val fp16Arithmetic: Boolean = false,
        val fp16Uniform: Boolean = false,
        val int8Packed: Boolean = false,
        val int8Storage: Boolean = false,
        val int8Arithmetic: Boolean = false,
        val int8Uniform: Boolean = false,
        val int16Packed: Boolean = false,
        val int16Storage: Boolean = false,
        val bf16Packed: Boolean = false,
        val bf16Storage: Boolean = false,
        val cooperativeMatrix: Boolean = false,
        val subgroupOps: Boolean = false,
    )

    data class CpuCores(
        val total: Int,
        val big: Int,
        val little: Int,
    )
}
