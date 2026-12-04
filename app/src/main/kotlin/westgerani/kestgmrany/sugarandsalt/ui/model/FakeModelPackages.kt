package westgerani.kestgmrany.sugarandsalt.ui.model

import westgerani.kestgmrany.sugarandsalt.upscale.ModelManifest
import westgerani.kestgmrany.sugarandsalt.upscale.ModelVariant
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleModel
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalePackage
import westgerani.kestgmrany.sugarandsalt.upscale.WeightPrecision
import java.io.File

internal val fakeModelPackages: List<UpscalePackage> =
    fakePackages("ncnn", "NCNN") + fakePackages("onnx", "ONNX")

private fun fakePackages(engine: String, format: String): List<UpscalePackage> =
    (1..10).map { index ->
        val number = index.toString().padStart(2, '0')
        val id = "${engine}_sample_$number"
        val name = "$format Sample $number"
        val precision = when (index % 3) {
            0 -> WeightPrecision.Int8
            1 -> WeightPrecision.Fp16
            else -> WeightPrecision.Fp32
        }
        val isMatting = index % 5 == 0
        val dir = File("fake/models/$engine/$number")
        val manifest = ModelManifest(
            id = id,
            name = name,
            engine = engine,
            task = if (isMatting) "matting" else "upscale",
            scale = if (isMatting) 1 else 4,
            tags = listOf(format, "sample"),
            weightPrecision = precision,
        )
        val scales = if (isMatting) listOf(1) else listOf(2, 3, 4)
        val variantCount = if (index % 3 == 0) 3 else if (index % 2 == 0) 2 else 1
        val models = (0 until variantCount).map { variantIndex ->
            val scale = scales[variantIndex % scales.size]
            UpscaleModel(
                dir = dir,
                manifest = manifest,
                variant = ModelVariant(
                    id = "v${variantIndex + 1}",
                    name = "x$scale",
                    scale = scale,
                ),
                modelFile = File(dir, "${id}_v${variantIndex + 1}.bin"),
                weightsFile = null,
                readme = null,
                weightPrecision = precision,
                weightPrecisionDetected = true,
            )
        }
        UpscalePackage(
            dir = dir,
            manifest = manifest,
            models = models,
            readme = "Sample description for $format card $number.",
            sizeBytes = index.toLong() * 32L * 1024L * 1024L,
            weightPrecision = precision,
            weightPrecisionDetected = true,
        )
    }
