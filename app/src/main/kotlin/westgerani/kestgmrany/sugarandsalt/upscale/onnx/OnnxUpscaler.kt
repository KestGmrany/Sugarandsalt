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

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import westgerani.kestgmrany.sugarandsalt.diagnostics.DiagLog
import java.io.File
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleBackend
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleConfig
import westgerani.kestgmrany.sugarandsalt.upscale.Upscaler

class OnnxUpscaler(
    private val modelPath: String,
    private val config: UpscaleConfig = UpscaleConfig(),
    private val workDir: File? = null,
) : Upscaler {

    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val sessionOptions: OrtSession.SessionOptions = buildOnnxSessionOptions(config, modelPath, workDir)
    private val session: OrtSession = environment.createSession(modelPath, sessionOptions)
    private val inputName: String = session.inputNames.firstOrNull() ?: error("Model has no input node")
    // Some exports (fp16 graphs) declare tensor(float16); feeding fp32 raises ORT_INVALID_ARGUMENT.
    private val inputType: OnnxJavaType =
        runCatching { (session.inputInfo[inputName]?.info as? TensorInfo)?.type }.getOrNull()
            ?: OnnxJavaType.FLOAT
    private val inputIsFp16: Boolean =
        inputType == OnnxJavaType.FLOAT16 || inputType == OnnxJavaType.BFLOAT16
    /** Exports with a static input shape reject any other tile size (e.g. 128x128); null = dynamic. */
    private val fixedInputSide: Int? = runCatching {
        val shape = (session.inputInfo[inputName]?.info as? TensorInfo)?.shape ?: return@runCatching null
        val height = shape.getOrNull(2) ?: 0L
        val width = shape.getOrNull(3) ?: 0L
        if (height > 0 && width > 0 && height == width) height.toInt() else null
    }.getOrNull()

    init {
        DiagLog.event(
            "onnx",
            "session model=${File(modelPath).name} backend=${config.backend} " +
                "threads=${config.intraOpThreads}/${config.interOpThreads} " +
                "log=${config.logLevel} verbosity=${config.logVerbosity} profiling=${config.profiling}",
        )
        if (config.backend == UpscaleBackend.Xnnpack) {
            warnIfXnnpackNotEngaged()
        }
    }

    /**
     * XNNPACK silently falls back to the CPU provider when it cannot take over the graph;
     * fp16 weights with inserted Cast nodes are the usual reason. Log it once per session so
     * a slow run can be explained straight from the diagnostics log.
     */
    private fun warnIfXnnpackNotEngaged() {
        if (!xnnpackEngaged()) {
            DiagLog.event(
                "onnx",
                "XNNPACK 未接管，已回退 CPU（model=${File(modelPath).name}, fp16=$inputIsFp16）",
            )
        }
    }

    /** ORT's Java API exposes no provider list, so fall back to a cheap, reliable marker:
     *  fp16 input graphs are the ones that get split by Cast nodes and end up on CPU. */
    private fun xnnpackEngaged(): Boolean = !inputIsFp16

    override val scale: Int = config.scale

    override suspend fun upscale(source: Bitmap, onProgress: (Float) -> Unit): Bitmap =
        withContext(Dispatchers.Default) {
            val bitmap = if (source.config == Bitmap.Config.ARGB_8888) {
                source
            } else {
                source.copy(Bitmap.Config.ARGB_8888, false)
            }
            val width = bitmap.width
            val height = bitmap.height
            val tileSize = fixedInputSide ?: config.tileSize.coerceIn(32, 1024)
            val overlap = if (fixedInputSide != null) 0 else config.tileOverlap.coerceIn(0, tileSize / 4)
            // Tiles advance by `step` while each one reads `overlap` extra pixels on every
            // side, so neighbouring outputs cover the seam twice; bounds are clamped at the
            // image edges, which is why the last tiles may be smaller than `tileSize`.
            // Advancing by at least half the tile keeps the tile count sane.
            val step = (tileSize - overlap * 2).coerceAtLeast(tileSize / 2)
            val columns = (width + step - 1) / step
            val rows = (height + step - 1) / step
            val total = (columns * rows).coerceAtLeast(1)
            val startedAt = System.currentTimeMillis()
            DiagLog.event("onnx", "upscale start ${width}x$height scale=$scale tiles=$total")

            val output = try {
                Bitmap.createBitmap(width * scale, height * scale, Bitmap.Config.ARGB_8888)
            } catch (t: Throwable) {
                DiagLog.event("onnx", "output alloc failed ${width * scale}x${height * scale}: ${t.message}")
                throw t
            }
            var finished = 0
            var runNanos = 0L
            var bufferNanos = 0L
            var decodeNanos = 0L
            // Scratch buffers reused across tiles: a 128px tile over 300+ tiles otherwise churns
            // hundreds of megabytes through the allocator for no reason.
            var pixels = IntArray(0)
            var floatBuffer: FloatBuffer? = null
            var halfBuffer: ShortBuffer? = null
            var decodePixels = IntArray(0)

            for (row in 0 until rows) {
                for (column in 0 until columns) {
                    ensureActive()
                    val x = column * step
                    val y = row * step
                    val left = (x - overlap).coerceAtLeast(0)
                    val top = (y - overlap).coerceAtLeast(0)
                    val right = (x + tileSize - overlap).coerceAtMost(width)
                    val bottom = (y + tileSize - overlap).coerceAtMost(height)
                    val realWidth = right - left
                    val realHeight = bottom - top
                    if (realWidth <= 0 || realHeight <= 0) continue
                    // Static-shape models reject anything but their fixed size: pad the edge
                    // tiles to the full square and crop the result afterwards.
                    val padRight = fixedInputSide != null && realWidth < tileSize
                    val padBottom = fixedInputSide != null && realHeight < tileSize
                    val tileWidth = if (padRight) tileSize else realWidth
                    val tileHeight = if (padBottom) tileSize else realHeight

                    val sampleCount = tileWidth * tileHeight
                    if (pixels.size < sampleCount) pixels = IntArray(sampleCount)
                    bitmap.getPixels(pixels, 0, tileWidth, left, top, realWidth, realHeight)
                    if (padRight || padBottom) {
                        for (py in 0 until tileHeight) {
                            val srcY = if (py < realHeight) py else realHeight - 1
                            for (px in 0 until tileWidth) {
                                if (px < realWidth && py < realHeight) continue
                                val srcX = if (px < realWidth) px else realWidth - 1
                                pixels[py * tileWidth + px] = pixels[srcY * tileWidth + srcX]
                            }
                        }
                    }

                    val t0 = System.nanoTime()
                    val shape = longArrayOf(1, 3, tileHeight.toLong(), tileWidth.toLong())
                    val tensor = if (inputIsFp16) {
                        OnnxTensor.createTensor(
                            environment,
                            fillHalfBuffer(pixels, sampleCount, halfBuffer).also { halfBuffer = it },
                            shape,
                            inputType,
                        )
                    } else {
                        OnnxTensor.createTensor(
                            environment,
                            fillFloatBuffer(pixels, sampleCount, floatBuffer).also { floatBuffer = it },
                            shape,
                        )
                    }
                    val t1 = System.nanoTime()
                    bufferNanos += t1 - t0
                    tensor.use { tensor ->
                        session.run(mapOf(inputName to tensor)).use { result ->
                            val t2 = System.nanoTime()
                            runNanos += t2 - t1
                            val value = result.get(0) as OnnxTensor
                            val outShape = value.info.shape
                            val outWidth = outShape?.getOrNull(3)?.toInt()?.takeIf { it > 0 } ?: (tileWidth * scale)
                            val outHeight = outShape?.getOrNull(2)?.toInt()?.takeIf { it > 0 } ?: (tileHeight * scale)
                            if (decodePixels.size < outWidth * outHeight) {
                                decodePixels = IntArray(outWidth * outHeight)
                            }
                            decodeIntoBitmap(
                                value.floatBuffer,
                                outWidth,
                                outHeight,
                                decodePixels,
                            )
                            decodeNanos += System.nanoTime() - t2
                            val keepWidth = realWidth * scale
                            val keepHeight = realHeight * scale
                            if (padRight || padBottom) {
                                output.setPixels(
                                    decodePixels,
                                    0,
                                    outWidth,
                                    left * scale,
                                    top * scale,
                                    keepWidth,
                                    keepHeight,
                                )
                            } else {
                                output.setPixels(
                                    decodePixels,
                                    0,
                                    outWidth,
                                    left * scale,
                                    top * scale,
                                    outWidth,
                                    outHeight,
                                )
                            }
                        }
                    }

                    finished++
                    onProgress(finished.toFloat() / total)
                }
            }
            DiagLog.event(
                "onnx",
                "upscale done in ${System.currentTimeMillis() - startedAt} ms " +
                    "run=${runNanos / 1_000_000} buffer=${bufferNanos / 1_000_000} " +
                    "decode=${decodeNanos / 1_000_000}",
            )
            output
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

    private fun fillHalfBuffer(pixels: IntArray, count: Int, reuse: ShortBuffer?): ShortBuffer {
        val buffer = if (reuse != null && reuse.capacity() >= count * 3) {
            reuse
        } else {
            ShortBuffer.allocate(count * 3)
        }
        buffer.clear()
        // A reused buffer keeps the capacity of a larger tile, so the limit has to be clamped to
        // the element count of this tile or ORT sees leftover elements and rejects the shape.
        buffer.limit(count * 3)
        for (index in 0 until count) {
            val color = pixels[index]
            buffer.put(index, floatToHalf(((color shr 16) and 0xFF) / 255f))
            buffer.put(count + index, floatToHalf(((color shr 8) and 0xFF) / 255f))
            buffer.put(count * 2 + index, floatToHalf((color and 0xFF) / 255f))
        }
        buffer.rewind()
        return buffer
    }

    // IEEE-754 binary16, round-to-nearest-even; the input range is always 0..1 so subnormals are
    // the only edge worth handling and they round to zero, matching the reference conversion.
    private fun floatToHalf(value: Float): Short {
        val bits = java.lang.Float.floatToRawIntBits(value)
        val sign = (bits ushr 16) and 0x8000
        var exponent = ((bits ushr 23) and 0xFF) - 127 + 15
        val mantissa = bits and 0x7FFFFF
        if (exponent <= 0) return sign.toShort()
        if (exponent >= 0x1F) return (sign or 0x7C00).toShort()
        val round = (mantissa + 0x1000) ushr 13
        var half = (exponent shl 10) + round
        if (half >= 0x7C00) half = 0x7C00
        return (sign or half).toShort()
    }

    private fun fillFloatBuffer(pixels: IntArray, count: Int, reuse: FloatBuffer?): FloatBuffer {
        val buffer = if (reuse != null && reuse.capacity() >= count * 3) {
            reuse
        } else {
            FloatBuffer.allocate(count * 3)
        }
        buffer.clear()
        // A reused buffer keeps the capacity of a larger tile, so the limit has to be clamped to
        // the element count of this tile or ORT sees leftover elements and rejects the shape.
        buffer.limit(count * 3)
        for (index in 0 until count) {
            val color = pixels[index]
            buffer.put(index, ((color shr 16) and 0xFF) / 255f)
            buffer.put(count + index, ((color shr 8) and 0xFF) / 255f)
            buffer.put(count * 2 + index, (color and 0xFF) / 255f)
        }
        buffer.rewind()
        return buffer
    }

    private fun decodeIntoBitmap(
        values: FloatBuffer,
        width: Int,
        height: Int,
        pixels: IntArray,
    ) {
        val count = width * height
        for (index in 0 until count) {
            // The model output is 0..1, so clamping is a pair of compares rather than a range
            // check, which matters over the tens of millions of pixels of a 4x upscale.
            val red = (values.get(index) * 255f + 0.5f).toInt().let { if (it < 0) 0 else if (it > 255) 255 else it }
            val green = (values.get(count + index) * 255f + 0.5f).toInt().let { if (it < 0) 0 else if (it > 255) 255 else it }
            val blue = (values.get(count * 2 + index) * 255f + 0.5f).toInt().let { if (it < 0) 0 else if (it > 255) 255 else it }
            pixels[index] = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }
    }
}
