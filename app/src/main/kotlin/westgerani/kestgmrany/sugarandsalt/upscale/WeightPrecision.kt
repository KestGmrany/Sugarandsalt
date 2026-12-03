package westgerani.kestgmrany.sugarandsalt.upscale

import java.io.File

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

    fun detect(engine: String, modelFile: File): String? {
        val key = modelFile.absolutePath + "|" + modelFile.length() + "|" + modelFile.lastModified()
        synchronized(cache) {
            cache[key]?.let { return it.ifEmpty { null } }
        }
        val value = if (engine.equals("ncnn", ignoreCase = true)) {
            detectNcnn(modelFile)
        } else {
            detectOnnx(modelFile)
        }
        synchronized(cache) {
            cache[key] = value.orEmpty()
        }
        return value
    }

    private fun detectNcnn(paramFile: File): String? = runCatching {
        if (paramFile.readText().contains("int8_scale_term")) Int8 else null
    }.getOrNull()

    private fun detectOnnx(modelFile: File): String? = runCatching {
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
