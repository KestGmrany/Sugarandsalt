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
