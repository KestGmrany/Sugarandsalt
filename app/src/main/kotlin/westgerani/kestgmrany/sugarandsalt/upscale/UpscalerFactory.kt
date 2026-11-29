package westgerani.kestgmrany.sugarandsalt.upscale

import java.io.File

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
        )
        model.isNcnn -> {
            val weights = model.weightsFile
                ?: error("NCNN 模型缺少 .bin 权重文件")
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
