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

package westgerani.kestgmrany.sugarandsalt.data

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import westgerani.kestgmrany.sugarandsalt.upscale.WeightPrecision

data class UpscaleModel(
    val dir: File,
    val manifest: ModelManifest,
    val variant: ModelVariant,
    val modelFile: File,
    val weightsFile: File?,
    val readme: String?,
    val weightPrecision: String?,
    val weightPrecisionDetected: Boolean,
    val graphInfo: ModelGraph.Info? = null,
) {
    val packageId: String get() = manifest.id

    val variantKey: String get() = variant.id ?: modelFile.nameWithoutExtension

    val id: String get() = "$packageId/$variantKey"

    val name: String get() = variant.name ?: variantKey

    val scale: Int get() = variant.scale ?: manifest.scale

    val isMatting: Boolean get() = manifest.task.equals("matting", ignoreCase = true)

    val sizeBytes: Long get() = modelFile.length() + (weightsFile?.length() ?: 0L)
}

data class UpscalePackage(
    val dir: File,
    val manifest: ModelManifest,
    val models: List<UpscaleModel>,
    val readme: String?,
    val sizeBytes: Long,
    val weightPrecision: String?,
    val weightPrecisionDetected: Boolean,
    val graphInfo: ModelGraph.Info? = null,
) {
    val id: String get() = manifest.id

    val name: String get() = manifest.name

    val tags: List<String> get() = manifest.tags

    val scales: List<Int> get() = models.map { it.scale }.distinct().sorted()
}

object ModelStore {

    var revision by mutableIntStateOf(0)
        private set

    private const val PREFS_NAME = "upscale_models"
    private const val KEY_SELECTED = "selected_model"
    private const val MODELS_DIR = "models"

    fun modelsRoot(context: Context): File =
        File(context.filesDir, MODELS_DIR).apply { if (!exists()) mkdirs() }

    private var cachedPackages: List<UpscalePackage>? = null
    private var cachedRevision = Int.MIN_VALUE

    fun listPackages(context: Context): List<UpscalePackage> {
        val cached = cachedPackages
        if (cached != null && cachedRevision == revision) return cached
        val loaded = modelsRoot(context)
            .listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.mapNotNull { readPackage(it) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
        cachedPackages = loaded
        cachedRevision = revision
        return loaded
    }

    fun readPackage(dir: File): UpscalePackage? {
        val infoFile = File(dir, "info.json")
        if (!infoFile.isFile) return null
        val manifest = ModelManifestCodec.decode(infoFile.readText()) ?: return null
        val variants = if (manifest.models.isNotEmpty()) {
            manifest.models
        } else {
            listOf(ModelVariant(files = manifest.files))
        }
        val readme = ModelPackage.readme(dir)
        val models = variants.mapNotNull { variant ->
            val files = variant.files ?: manifest.files ?: return@mapNotNull null
            val modelFile = File(dir, files.model).takeIf { it.isFile } ?: return@mapNotNull null
            val weightsFile = files.weights?.let { name ->
                File(dir, name).takeIf { it.isFile }
            }
            val declared = WeightPrecision.normalize(variant.weightPrecision)
                ?: WeightPrecision.normalize(manifest.weightPrecision)
            val detected = if (declared == null) {
                WeightPrecision.detect(modelFile)
            } else {
                null
            }
            val graphInfo = ModelGraph.inspect(modelFile)
            UpscaleModel(
                dir = dir,
                manifest = manifest,
                variant = variant,
                modelFile = modelFile,
                weightsFile = weightsFile,
                readme = readme,
                weightPrecision = declared ?: detected,
                weightPrecisionDetected = declared == null && detected != null,
                graphInfo = graphInfo,
            )
        }
        if (models.isEmpty()) return null
        val size = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val precisions = models.mapNotNull { it.weightPrecision }.distinct()
        return UpscalePackage(
            dir = dir,
            manifest = manifest,
            models = models,
            readme = readme,
            sizeBytes = size,
            weightPrecision = precisions.singleOrNull(),
            weightPrecisionDetected = models.any { it.weightPrecisionDetected },
            graphInfo = models.firstNotNullOfOrNull { it.graphInfo },
        )
    }

    fun listModels(context: Context): List<UpscaleModel> =
        listPackages(context).flatMap { it.models }

    fun selectedId(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_SELECTED, null)

    fun setSelectedId(context: Context, id: String?) {
        if (selectedId(context) == id) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED, id)
            .apply()
        // Bump the revision so the home page picks up the switch from the model page.
        revision++
    }

    fun selectedModel(context: Context): UpscaleModel? {
        val id = selectedId(context) ?: return null
        return listModels(context).firstOrNull { it.id == id }
    }

    fun importModel(context: Context, uri: Uri): ModelImportResult {
        val result = ModelPackage.import(context, uri)
        if (result is ModelImportResult.Success) {
            val first = readPackage(result.dir)?.models?.firstOrNull()
            if (first != null) {
                setSelectedId(context, first.id)
            }
            revision++
        }
        return result
    }

    fun prepareModel(context: Context, uri: Uri): ModelPrepareResult =
        ModelPackage.prepare(context, uri)

    fun commitModel(context: Context, ready: ModelPrepareResult.Ready): ModelImportResult {
        val result = ModelPackage.commit(context, ready)
        if (result is ModelImportResult.Success) {
            readPackage(result.dir)?.models?.firstOrNull()?.let { setSelectedId(context, it.id) }
            revision++
        }
        return result
    }

    fun discardModel(ready: ModelPrepareResult.Ready) {
        ModelPackage.discard(ready)
    }

    fun cleanStaleImports(context: Context) {
        try {
            modelsRoot(context)
                .listFiles()
                ?.filter { it.isDirectory && it.name.startsWith(".import_") }
                ?.forEach { it.deleteRecursively() }
        } catch (_: Exception) {
        }
    }

    fun importOnnxFiles(context: Context, uris: List<Uri>): ModelImportResult {
        val result = ModelPackage.importOnnxFiles(context, uris)
        if (result is ModelImportResult.Success) {
            readPackage(result.dir)?.models?.firstOrNull()?.let { setSelectedId(context, it.id) }
            revision++
        }
        return result
    }

    fun deleteModel(context: Context, modelPackage: UpscalePackage): Boolean {
        val deleted = modelPackage.dir.deleteRecursively()
        if (deleted) {
            val selected = selectedId(context)
            if (selected != null && selected.startsWith("${modelPackage.id}/")) {
                setSelectedId(context, null)
            }
            revision++
        }
        return deleted
    }

    fun reloadModel(modelPackage: UpscalePackage): UpscalePackage? = readPackage(modelPackage.dir)
}
