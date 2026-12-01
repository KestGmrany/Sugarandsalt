package westgerani.kestgmrany.sugarandsalt.upscale

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtLoggingLevel
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import android.graphics.Bitmap
import android.graphics.Canvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import java.util.EnumSet

class OnnxUpscaler(
    private val modelPath: String,
    private val config: UpscaleConfig = UpscaleConfig(),
    private val workDir: File? = null,
) : Upscaler {

    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val sessionOptions: OrtSession.SessionOptions = buildSessionOptions()
    private val session: OrtSession = environment.createSession(modelPath, sessionOptions)
    private val inputName: String = session.inputNames.firstOrNull() ?: error("Model has no input node")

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
            val tileSize = config.tileSize.coerceIn(32, 1024)
            val overlap = config.tileOverlap.coerceIn(0, tileSize / 4)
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

                    val input = pixelsToFloatBuffer(pixels)
                    OnnxTensor.createTensor(
                        environment,
                        input,
                        longArrayOf(1, 3, tileHeight.toLong(), tileWidth.toLong()),
                    ).use { tensor ->
                        session.run(mapOf(inputName to tensor)).use { result ->
                            val value = result.get(0) as OnnxTensor
                            val shape = value.info.shape
                            val outWidth = shape?.getOrNull(3)?.toInt()?.takeIf { it > 0 } ?: (tileWidth * scale)
                            val outHeight = shape?.getOrNull(2)?.toInt()?.takeIf { it > 0 } ?: (tileHeight * scale)
                            val tileBitmap = floatBufferToBitmap(value.floatBuffer, outWidth, outHeight)
                            canvas.drawBitmap(
                                tileBitmap,
                                (left * scale).toFloat(),
                                (top * scale).toFloat(),
                                null,
                            )
                            tileBitmap.recycle()
                        }
                    }

                    finished++
                    onProgress(finished.toFloat() / total)
                }
            }
            output
        }

    override fun close() {
        runCatching { session.close() }
        runCatching { sessionOptions.close() }
    }

    private fun buildSessionOptions(): OrtSession.SessionOptions =
        OrtSession.SessionOptions().apply {
            setOptimizationLevel(
                when (config.graphOptLevel) {
                    UpscaleGraphOptLevel.Disable -> OrtSession.SessionOptions.OptLevel.NO_OPT
                    UpscaleGraphOptLevel.Basic -> OrtSession.SessionOptions.OptLevel.BASIC_OPT
                    UpscaleGraphOptLevel.Extended -> OrtSession.SessionOptions.OptLevel.EXTENDED_OPT
                    UpscaleGraphOptLevel.All -> OrtSession.SessionOptions.OptLevel.ALL_OPT
                    UpscaleGraphOptLevel.Layout -> OrtSession.SessionOptions.OptLevel.LAYOUT_OPT
                },
            )
            setExecutionMode(
                when (config.executionMode) {
                    UpscaleExecutionMode.Sequential -> OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL
                    UpscaleExecutionMode.Parallel -> OrtSession.SessionOptions.ExecutionMode.PARALLEL
                },
            )
            setIntraOpNumThreads(config.intraOpThreads.coerceAtLeast(1))
            setInterOpNumThreads(config.interOpThreads.coerceAtLeast(1))
            setMemoryPatternOptimization(config.memoryPattern)
            setCPUArenaAllocator(config.cpuMemArena)
            setDeterministicCompute(config.deterministicCompute)
            if (config.disablePerSessionThreads) {
                disablePerSessionThreads()
            }
            setSessionLogLevel(
                when (config.logLevel) {
                    UpscaleLogLevel.Fatal -> OrtLoggingLevel.ORT_LOGGING_LEVEL_FATAL
                    UpscaleLogLevel.Error -> OrtLoggingLevel.ORT_LOGGING_LEVEL_ERROR
                    UpscaleLogLevel.Warning -> OrtLoggingLevel.ORT_LOGGING_LEVEL_WARNING
                    UpscaleLogLevel.Info -> OrtLoggingLevel.ORT_LOGGING_LEVEL_INFO
                    UpscaleLogLevel.Verbose -> OrtLoggingLevel.ORT_LOGGING_LEVEL_VERBOSE
                },
            )
            setSessionLogVerbosityLevel(config.logVerbosity.coerceAtLeast(0))
            if (config.denormalAsZero) {
                addConfigEntry("session.set_denormal_as_zero", "1")
            }
            addConfigEntry(
                "session.intra_op.allow_spinning",
                if (config.intraOpAllowSpinning) "1" else "0",
            )
            addConfigEntry(
                "session.inter_op.allow_spinning",
                if (config.interOpAllowSpinning) "1" else "0",
            )
            if (config.mlasBf16Gemm) {
                addConfigEntry("mlas.enable_gemm_fastmath_arm64_bfloat16", "1")
            }
            if (config.optimizedModelCopy && workDir != null) {
                val dir = File(workDir, "optimized").apply { mkdirs() }
                val name = File(modelPath).nameWithoutExtension + ".onnx"
                setOptimizedModelFilePath(File(dir, name).absolutePath)
            }
            if (config.profiling && workDir != null) {
                val dir = File(workDir, "profiles").apply { mkdirs() }
                enableProfiling(File(dir, "profile_${System.currentTimeMillis()}.json").absolutePath)
            }
            when (config.backend) {
                UpscaleBackend.Cpu -> Unit
                UpscaleBackend.Xnnpack -> addXnnpack(
                    mapOf("intra_op_num_threads" to config.xnnpackThreads.toString()),
                )
                UpscaleBackend.Nnapi -> {
                    val flags = EnumSet.noneOf(NNAPIFlags::class.java)
                    if (config.nnapiFp16) flags.add(NNAPIFlags.USE_FP16)
                    if (config.nnapiNchw) flags.add(NNAPIFlags.USE_NCHW)
                    if (config.nnapiCpuOnly) {
                        flags.add(NNAPIFlags.CPU_ONLY)
                    } else if (config.nnapiCpuDisabled) {
                        flags.add(NNAPIFlags.CPU_DISABLED)
                    }
                    if (flags.isEmpty()) addNnapi() else addNnapi(flags)
                }
            }
        }

    private fun pixelsToFloatBuffer(pixels: IntArray): FloatBuffer {
        val count = pixels.size
        val buffer = FloatBuffer.allocate(count * 3)
        for (index in 0 until count) {
            val color = pixels[index]
            buffer.put(index, ((color shr 16) and 0xFF) / 255f)
            buffer.put(count + index, ((color shr 8) and 0xFF) / 255f)
            buffer.put(count * 2 + index, (color and 0xFF) / 255f)
        }
        buffer.rewind()
        return buffer
    }

    private fun floatBufferToBitmap(values: FloatBuffer, width: Int, height: Int): Bitmap {
        val count = width * height
        val pixels = IntArray(count)
        for (index in 0 until count) {
            val red = (values.get(index) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val green = (values.get(count + index) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val blue = (values.get(count * 2 + index) * 255f + 0.5f).toInt().coerceIn(0, 255)
            pixels[index] = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
