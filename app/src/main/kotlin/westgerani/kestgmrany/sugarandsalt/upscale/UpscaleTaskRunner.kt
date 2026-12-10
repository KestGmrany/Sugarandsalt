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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import westgerani.kestgmrany.sugarandsalt.data.UpscaleModel
import westgerani.kestgmrany.sugarandsalt.service.UpscaleRequest
import westgerani.kestgmrany.sugarandsalt.service.UpscaleTask
import westgerani.kestgmrany.sugarandsalt.service.UpscaleTaskService
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnOptions
import java.io.File

object UpscaleTaskRunner {

    private const val InputName = "upscale_input.png"

    private const val OutputName = "upscale_output.png"

    private const val TaskTimeoutMillis = 30L * 60L * 1000L

    suspend fun run(
        context: Context,
        source: Bitmap,
        model: UpscaleModel,
        options: NcnnOptions,
        onProgress: (Float) -> Unit,
    ): Bitmap? = coroutineScope {
        if (model.isMatting) {
            return@coroutineScope withContext(Dispatchers.Default) {
                runCatching {
                    UpscalerFactory.create(model, options).use { upscaler ->
                        upscaler.upscale(source) { value -> onProgress(value) }
                    }
                }.getOrNull()
            }
        }
        val weights = model.weightsFile ?: return@coroutineScope null
        val inputFile = File(context.cacheDir, InputName)
        val outputFile = File(context.cacheDir, OutputName)
        withContext(Dispatchers.IO) {
            runCatching {
                outputFile.delete()
                inputFile.outputStream().use { stream ->
                    source.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
            }.isSuccess
        }
        UpscaleTask.reset()
        UpscaleTaskService.start(
            context,
            UpscaleRequest(
                input = inputFile.absolutePath,
                output = outputFile.absolutePath,
                param = model.modelFile.absolutePath,
                weights = weights.absolutePath,
                scale = model.scale,
                tile = options.tileSize,
                overlap = options.tileOverlap,
                threads = options.threads,
                options = options.encode().joinToString(","),
            ),
        )
        val watcher = launch { UpscaleTask.progress.collect { value -> onProgress(value) } }
        withTimeoutOrNull(TaskTimeoutMillis) { UpscaleTask.finished.first { it } }
        watcher.cancel()
        val path = UpscaleTask.outputPath.value
        if (path == null) {
            null
        } else {
            withContext(Dispatchers.IO) { BitmapFactory.decodeFile(path) }
        }
    }
}
