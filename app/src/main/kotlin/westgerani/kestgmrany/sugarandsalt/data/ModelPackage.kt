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

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import westgerani.kestgmrany.sugarandsalt.R
import java.io.File
import java.util.zip.ZipFile
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnUpscaler
import westgerani.kestgmrany.sugarandsalt.upscale.WeightPrecision

sealed interface ModelImportResult {
    data class Success(val manifest: ModelManifest, val dir: File) : ModelImportResult

    data class Failure(val message: String) : ModelImportResult
}

sealed interface ModelPrepareResult {
    data class Ready(
        val manifest: ModelManifest,
        val root: File,
        val archiveName: String,
        val archiveSize: Long,
        val modelNames: List<String>,
        val totalSize: Long,
        val weightPrecision: String?,
        val weightPrecisionDetected: Boolean,
    ) : ModelPrepareResult

    data class Failure(val message: String) : ModelPrepareResult
}

object ModelPackage {

    private const val MAX_ENTRIES = 256
    private const val MAX_TOTAL_BYTES = 2L * 1024L * 1024L * 1024L
    private const val MAX_SINGLE_BYTES = 2L * 1024L * 1024L * 1024L
    private const val MAX_README_BYTES = 200_000L

    fun prepare(context: Context, uri: Uri): ModelPrepareResult {
        val archiveName = displayName(context, uri).orEmpty()
        val cacheFile = File(context.cacheDir, "model_import_${System.currentTimeMillis()}.zip")
        val tempDir = File(context.filesDir, "models/.import_${System.currentTimeMillis()}")
        var keepRoot = false
        return try {
            if (!copyToCache(context, uri, cacheFile)) {
                return ModelPrepareResult.Failure(context.getString(R.string.model_err_read_archive))
            }
            val archiveSize = cacheFile.length()
            val extractError = extract(context, cacheFile, tempDir)
            if (extractError != null) return ModelPrepareResult.Failure(extractError)

            val root = resolveRoot(tempDir)
                ?: return ModelPrepareResult.Failure(context.getString(R.string.model_err_empty_archive))
            val manifest = readManifest(root)
                ?: return ModelPrepareResult.Failure(context.getString(R.string.model_err_no_manifest))
            val variants = if (manifest.models.isNotEmpty()) {
                manifest.models
            } else {
                listOf(ModelVariant(files = manifest.files))
            }
            if (variants.size > 16) {
                return ModelPrepareResult.Failure(context.getString(R.string.model_err_too_many_variants))
            }
            val isNcnn = manifest.engine.equals("ncnn", ignoreCase = true)
            val names = ArrayList<String>(variants.size)
            var primaryModelFile: File? = null
            variants.forEach { variant ->
                val files = variant.files ?: manifest.files
                    ?: return ModelPrepareResult.Failure(context.getString(R.string.model_err_variant_no_files))
                names.add(files.model)
                val modelFile = File(root, files.model)
                if (!modelFile.isFile) {
                    return ModelPrepareResult.Failure(context.getString(R.string.model_err_model_missing, files.model))
                }
                if (primaryModelFile == null) {
                    primaryModelFile = modelFile
                }
                if (isNcnn) {
                    val weightsName = files.weights
                        ?: return ModelPrepareResult.Failure(context.getString(R.string.model_err_ncnn_no_bin, files.model))
                    val weightsFile = File(root, weightsName)
                    if (!weightsFile.isFile) {
                        return ModelPrepareResult.Failure(context.getString(R.string.model_err_weights_missing, weightsName))
                    }
                    if (!NcnnUpscaler.probe(modelFile, weightsFile, 2)) {
                        return ModelPrepareResult.Failure(
                            context.getString(R.string.model_err_ncnn_load, files.model),
                        )
                    }
                } else {
                    files.external.forEach { name ->
                        if (!File(root, name).isFile) {
                            return ModelPrepareResult.Failure(context.getString(R.string.model_err_external_missing, name))
                        }
                    }
                    val sessionError = verify(modelFile)
                    if (sessionError != null) {
                        return ModelPrepareResult.Failure(
                            context.getString(R.string.model_err_onnx_load, files.model, sessionError),
                        )
                    }
                }
            }
            keepRoot = true
            val declared = WeightPrecision.normalize(manifest.weightPrecision)
                ?: variants.firstNotNullOfOrNull { WeightPrecision.normalize(it.weightPrecision) }
            val detected = if (declared == null) {
                primaryModelFile?.let { WeightPrecision.detect(manifest.engine, it) }
            } else {
                null
            }
            ModelPrepareResult.Ready(
                manifest = manifest,
                root = root,
                archiveName = archiveName,
                archiveSize = archiveSize,
                modelNames = names,
                totalSize = root.walkTopDown().filter { it.isFile }.sumOf { it.length() },
                weightPrecision = declared ?: detected,
                weightPrecisionDetected = declared == null && detected != null,
            )
        } catch (t: Throwable) {
            ModelPrepareResult.Failure(t.message ?: t::class.java.simpleName)
        } finally {
            try {
                cacheFile.delete()
            } catch (_: Throwable) {
            }
            if (!keepRoot) {
                try {
                    tempDir.deleteRecursively()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun commit(context: Context, ready: ModelPrepareResult.Ready): ModelImportResult {
        val root = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }
        val target = File(root, sanitizeId(ready.manifest.id))
        return try {
            if (target.exists()) target.deleteRecursively()
            val moved = ready.root.renameTo(target) || run {
                val copied = ready.root.copyRecursively(target, overwrite = true)
                if (copied) {
                    try {
                        ready.root.deleteRecursively()
                    } catch (_: Throwable) {
                    }
                }
                copied
            }
            if (!moved) return ModelImportResult.Failure(context.getString(R.string.model_err_write))
            val targetInfo = File(target, "info.json")
            if (!targetInfo.isFile) {
                try {
                    targetInfo.writeText(
                        ModelManifestCodec.json.encodeToString(ModelManifest.serializer(), ready.manifest),
                    )
                } catch (_: Throwable) {
                }
            }
            ModelImportResult.Success(ready.manifest, target)
        } catch (t: Throwable) {
            ModelImportResult.Failure(t.message ?: t::class.java.simpleName)
        }
    }

    fun discard(ready: ModelPrepareResult.Ready) {
        try {
            ready.root.deleteRecursively()
        } catch (_: Throwable) {
        }
    }

    fun import(context: Context, uri: Uri): ModelImportResult {
        val cacheFile = File(context.cacheDir, "model_import_${System.currentTimeMillis()}.zip")
        val tempDir = File(context.filesDir, "models/.import_${System.currentTimeMillis()}")
        return try {
            if (!copyToCache(context, uri, cacheFile)) {
                return ModelImportResult.Failure(context.getString(R.string.model_err_read_archive))
            }
            val extractError = extract(context, cacheFile, tempDir)
            if (extractError != null) return ModelImportResult.Failure(extractError)

            val root = resolveRoot(tempDir) ?: return ModelImportResult.Failure(context.getString(R.string.model_err_empty_archive))
            val manifest = readManifest(root) ?: return ModelImportResult.Failure(context.getString(R.string.model_err_no_manifest))
            val variants = if (manifest.models.isNotEmpty()) {
                manifest.models
            } else {
                listOf(ModelVariant(files = manifest.files))
            }
            if (variants.size > 16) {
                return ModelImportResult.Failure(context.getString(R.string.model_err_too_many_variants))
            }
            val isNcnn = manifest.engine.equals("ncnn", ignoreCase = true)
            variants.forEach { variant ->
                val files = variant.files ?: manifest.files
                    ?: return ModelImportResult.Failure(context.getString(R.string.model_err_variant_no_files))
                val modelFile = File(root, files.model)
                if (!modelFile.isFile) {
                    return ModelImportResult.Failure(context.getString(R.string.model_err_model_missing, files.model))
                }
                if (isNcnn) {
                    val weightsName = files.weights
                        ?: return ModelImportResult.Failure(context.getString(R.string.model_err_ncnn_no_bin, files.model))
                    val weightsFile = File(root, weightsName)
                    if (!weightsFile.isFile) {
                        return ModelImportResult.Failure(context.getString(R.string.model_err_weights_missing, weightsName))
                    }
                    if (!NcnnUpscaler.probe(modelFile, weightsFile, 2)) {
                        return ModelImportResult.Failure(
                            context.getString(R.string.model_err_ncnn_load, files.model),
                        )
                    }
                } else {
                    files.external.forEach { name ->
                        if (!File(root, name).isFile) {
                            return ModelImportResult.Failure(context.getString(R.string.model_err_external_missing, name))
                        }
                    }
                    val sessionError = verify(modelFile)
                    if (sessionError != null) {
                        return ModelImportResult.Failure(context.getString(R.string.model_err_onnx_load, files.model, sessionError))
                    }
                }
            }

            val target = File(File(context.filesDir, "models"), sanitizeId(manifest.id))
            if (target.exists()) target.deleteRecursively()
            if (!root.copyRecursively(target, overwrite = true)) {
                return ModelImportResult.Failure(context.getString(R.string.model_err_write))
            }
            val targetInfo = File(target, "info.json")
            if (!targetInfo.isFile) {
                try {
                    targetInfo.writeText(
                        ModelManifestCodec.json.encodeToString(ModelManifest.serializer(), manifest),
                    )
                } catch (_: Throwable) {
                }
            }
            ModelImportResult.Success(manifest, target)
        } catch (t: Throwable) {
            ModelImportResult.Failure(t.message ?: t::class.java.simpleName)
        } finally {
            try {
                cacheFile.delete()
            } catch (_: Throwable) {
            }
            try {
                tempDir.deleteRecursively()
            } catch (_: Throwable) {
            }
        }
    }

    fun importOnnxFiles(
        context: Context,
        uris: List<Uri>,
        scale: Int = 4,
    ): ModelImportResult {
        if (uris.isEmpty()) return ModelImportResult.Failure(context.getString(R.string.model_err_no_files))
        val files = ArrayList<Pair<Uri, String>>(uris.size)
        uris.forEach { uri ->
            val name = displayName(context, uri) ?: return ModelImportResult.Failure(context.getString(R.string.model_err_no_name))
            files.add(uri to name)
        }
        val onnx = files.filter { it.second.endsWith(".onnx", ignoreCase = true) }
        if (onnx.size != 1) return ModelImportResult.Failure(context.getString(R.string.model_err_single_onnx))
        val modelFileName = onnx.first().second
        val externalNames = files.map { it.second }.filter { it != modelFileName }
        val baseName = modelFileName.substringBeforeLast('.').ifEmpty { "onnx" }
        val root = ModelStore.modelsRoot(context)
        var target = File(root, sanitizeId(baseName))
        var suffix = 1
        while (target.exists()) {
            target = File(root, "${sanitizeId(baseName)}-$suffix")
            suffix++
        }
        return try {
            if (!target.mkdirs()) return ModelImportResult.Failure(context.getString(R.string.model_err_mkdir))
            files.forEach { entry ->
                val input = context.contentResolver.openInputStream(entry.first)
                    ?: return ModelImportResult.Failure(context.getString(R.string.model_err_read_file, entry.second))
                input.use { source ->
                    File(target, entry.second).outputStream().use { sink -> source.copyTo(sink) }
                }
            }
            val manifest = ModelManifest(
                id = target.name,
                name = baseName,
                engine = "onnx",
                scale = scale,
                files = ModelFiles(model = modelFileName, external = externalNames),
            )
            File(target, "info.json").writeText(ModelManifestCodec.encode(manifest))
            ModelImportResult.Success(manifest, target)
        } catch (t: Throwable) {
            try {
                target.deleteRecursively()
            } catch (_: Throwable) {
            }
            ModelImportResult.Failure(t.message ?: t::class.java.simpleName)
        }
    }

    fun displayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()

    fun readme(root: File): String? {
        val file = listOf("README.md", "readme.md", "README.txt", "README")
            .map { File(root, it) }
            .firstOrNull { it.isFile }
            ?: return null
        if (file.length() > MAX_README_BYTES) return null
        return runCatching { file.readText() }.getOrNull()
    }

    private fun copyToCache(context: Context, uri: Uri, target: File): Boolean = runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return false
        input.use { source ->
            target.outputStream().use { sink ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = source.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_TOTAL_BYTES) return false
                    sink.write(buffer, 0, read)
                }
            }
        }
        target.length() > 0L
    }.getOrDefault(false)

    private fun extract(context: Context, archive: File, target: File): String? {
        return runCatching {
            target.mkdirs()
            ZipFile(archive).use { zip ->
                val entries = zip.entries().toList().filter { !it.isDirectory }
                if (entries.size > MAX_ENTRIES) return context.getString(R.string.model_err_too_many_entries, MAX_ENTRIES)
                val prefix = commonPrefix(entries.map { it.name })
                val rootPath = target.canonicalPath + File.separator
                var total = 0L
                entries.forEach { entry ->
                    val relative = entry.name.removePrefix(prefix)
                    if (relative.isNotBlank() && !isIgnored(relative)) {
                        val outFile = File(target, relative)
                        if (!outFile.canonicalPath.startsWith(rootPath)) {
                            return context.getString(R.string.model_err_bad_path, entry.name)
                        }
                        outFile.parentFile?.mkdirs()
                        zip.getInputStream(entry).use { input ->
                            outFile.outputStream().use { output ->
                                val buffer = ByteArray(64 * 1024)
                                var written = 0L
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    written += read
                                    total += read
                                    if (written > MAX_SINGLE_BYTES || total > MAX_TOTAL_BYTES) {
                                        return context.getString(R.string.model_err_too_large)
                                    }
                                    output.write(buffer, 0, read)
                                }
                            }
                        }
                    }
                }
            }
            null
        }.getOrElse { it.message ?: it::class.java.simpleName }
    }

    private fun resolveRoot(dir: File): File? {
        val children = dir.listFiles().orEmpty()
        if (children.size == 1 && children[0].isDirectory) return children[0]
        return dir.takeIf { children.isNotEmpty() }
    }

    private fun readManifest(root: File): ModelManifest? {
        val infoFile = File(root, "info.json")
        if (infoFile.isFile) {
            ModelManifestCodec.decode(infoFile.readText())?.let { return it }
        }
        val files = root.listFiles().orEmpty()
        val onnx = files.firstOrNull { it.isFile && it.name.endsWith(".onnx", true) }
        if (onnx != null) {
            val base = onnx.name.substringBeforeLast('.')
            return ModelManifest(
                id = base,
                name = base,
                files = ModelFiles(model = onnx.name),
            )
        }
        val param = files.firstOrNull { it.isFile && it.name.endsWith(".param", true) }
        val bin = files.firstOrNull { it.isFile && it.name.endsWith(".bin", true) }
        if (param != null && bin != null) {
            return ModelManifest(
                id = param.name.substringBeforeLast('.'),
                name = param.name.substringBeforeLast('.'),
                engine = "ncnn",
                files = ModelFiles(model = param.name, weights = bin.name),
            )
        }
        return null
    }

    private fun verify(modelFile: File): String? = runCatching {
        val environment = OrtEnvironment.getEnvironment()
        val options = OrtSession.SessionOptions()
        try {
            environment.createSession(modelFile.absolutePath, options).close()
        } finally {
            try {
                options.close()
            } catch (_: Throwable) {
            }
        }
        null
    }.getOrElse { it.message ?: it::class.java.simpleName }

    private fun commonPrefix(names: List<String>): String {
        if (names.isEmpty()) return ""
        if (names.any { !it.contains('/') }) return ""
        val first = names.first().substringBefore('/')
        return if (names.all { it.substringBefore('/') == first }) "$first/" else ""
    }

    private fun isIgnored(name: String): Boolean =
        name.startsWith("__MACOSX/") || name.endsWith(".DS_Store") || name.startsWith(".")

    private fun sanitizeId(id: String): String =
        id.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_").trim().ifBlank { "model" }
}
