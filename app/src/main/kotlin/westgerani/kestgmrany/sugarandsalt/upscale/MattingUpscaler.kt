package westgerani.kestgmrany.sugarandsalt.upscale

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.roundToInt
import kotlin.math.sqrt

class MattingUpscaler(
    modelPath: String,
    private val spec: MattingSpec = MattingSpec(),
    private val config: UpscaleConfig = UpscaleConfig(),
    workDir: File? = null,
) : Upscaler {

    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val sessionOptions: OrtSession.SessionOptions = buildOnnxSessionOptions(config, modelPath, workDir)
    private val session: OrtSession = environment.createSession(modelPath, sessionOptions)
    private val inputName: String = session.inputNames.firstOrNull() ?: error("Model has no input node")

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
            val tileSize = config.tileSize.coerceIn(32, 1024)
            val overlap = config.tileOverlap.coerceIn(0, tileSize / 4)
            val step = (tileSize - overlap * 2).coerceAtLeast(16)
            val columns = ((width + step - 1) / step).coerceAtLeast(1)
            val rows = ((height + step - 1) / step).coerceAtLeast(1)
            val total = columns * rows
            val side = if (spec.size > 0) spec.size else tileSize.coerceIn(64, 1024)

            val mask = FloatArray(width * height)
            val weight = FloatArray(width * height)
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

                    val tile = if (tileWidth == width && tileHeight == height) {
                        bitmap
                    } else {
                        Bitmap.createBitmap(bitmap, left, top, tileWidth, tileHeight)
                    }
                    val scaled = if (tileWidth == side && tileHeight == side) {
                        tile
                    } else {
                        Bitmap.createScaledBitmap(tile, side, side, true)
                    }
                    val pixels = IntArray(side * side)
                    scaled.getPixels(pixels, 0, side, 0, 0, side, side)
                    if (scaled !== tile) scaled.recycle()
                    if (tile !== bitmap) tile.recycle()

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

                    var raw = FloatArray(0)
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
                                raw = FloatArray(size)
                                fillMask(value, raw, 0)
                            }
                        }
                    }

                    if (raw.isNotEmpty()) {
                        val maskSide = sqrt(raw.size.toFloat()).roundToInt().coerceAtLeast(1)
                        var minValue = Float.MAX_VALUE
                        var maxValue = -Float.MAX_VALUE
                        raw.forEach { value ->
                            if (value < minValue) minValue = value
                            if (value > maxValue) maxValue = value
                        }
                        val span = (maxValue - minValue).takeIf { it > 1e-6f } ?: 1f
                        for (ty in 0 until tileHeight) {
                            val maskY = (ty * maskSide / tileHeight).coerceIn(0, maskSide - 1)
                            val rowWeight = edgeWeight(ty, tileHeight, overlap, top == 0, bottom == height)
                            val rowIndex = (top + ty) * width
                            for (tx in 0 until tileWidth) {
                                val maskX = (tx * maskSide / tileWidth).coerceIn(0, maskSide - 1)
                                var alpha = (raw[maskY * maskSide + maskX] - minValue) / span
                                if (spec.invert) alpha = 1f - alpha
                                val cellWeight = rowWeight * edgeWeight(tx, tileWidth, overlap, left == 0, right == width)
                                val index = rowIndex + left + tx
                                mask[index] += alpha.coerceIn(0f, 1f) * cellWeight
                                weight[index] += cellWeight
                            }
                        }
                    }

                    finished++
                    onProgress(0.9f * finished / total)
                }
            }

            val output = IntArray(width * height)
            bitmap.getPixels(output, 0, width, 0, 0, width, height)
            for (index in output.indices) {
                val cellWeight = weight[index]
                val alpha = if (cellWeight > 0f) mask[index] / cellWeight else 0f
                val value = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
                output[index] = (output[index] and 0x00FFFFFF) or (value shl 24)
            }
            val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            result.setPixels(output, 0, width, 0, 0, width, height)
            onProgress(1f)
            result
        }

    override fun close() {
        runCatching { session.close() }
        runCatching { sessionOptions.close() }
    }

    private fun edgeWeight(index: Int, size: Int, overlap: Int, atStart: Boolean, atEnd: Boolean): Float {
        if (overlap <= 0) return 1f
        val head = if (atStart) 1f else (index + 1).toFloat() / (overlap + 1)
        val tailIndex = size - 1 - index
        val tail = if (atEnd) 1f else (tailIndex + 1).toFloat() / (overlap + 1)
        return minOf(head, tail).coerceIn(0f, 1f)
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
