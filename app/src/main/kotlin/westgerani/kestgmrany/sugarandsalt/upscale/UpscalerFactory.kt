package westgerani.kestgmrany.sugarandsalt.upscale

import java.io.File
import westgerani.kestgmrany.sugarandsalt.data.MattingSpec
import westgerani.kestgmrany.sugarandsalt.data.UpscaleModel
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnOptions
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnUpscaler
import westgerani.kestgmrany.sugarandsalt.upscale.onnx.MattingUpscaler
import westgerani.kestgmrany.sugarandsalt.upscale.onnx.OnnxUpscaler

object UpscalerFactory {

    fun create(
        model: UpscaleModel,
        ncnnOptions: NcnnOptions,
        onnxConfig: UpscaleConfig,
        workDir: File? = null,
    ): Upscaler = when {
        model.isMatting -> MattingUpscaler(
            modelPath = model.modelFile.absolutePath,
            spec = model.manifest.matting ?: MattingSpec(),
            config = onnxConfig,
            workDir = workDir,
        )
        model.isNcnn -> {
            val weights = model.weightsFile
                ?: error("NCNN model is missing its .bin weights")
            NcnnUpscaler(
                paramFile = model.modelFile,
                weightsFile = weights,
                options = ncnnOptions,
                scale = model.scale,
            )
        }
        else -> OnnxUpscaler(
            modelPath = model.modelFile.absolutePath,
            config = onnxConfig.copy(scale = model.scale),
            workDir = workDir,
        )
    }
}
