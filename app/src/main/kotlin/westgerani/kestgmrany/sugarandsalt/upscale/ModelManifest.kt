package westgerani.kestgmrany.sugarandsalt.upscale

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
data class ModelManifest(
    val schema: Int = 1,
    val id: String,
    val name: String,
    val engine: String = "onnx",
    val task: String = "upscale",
    val scale: Int = 4,
    val tags: List<String> = emptyList(),
    val input: ModelInputSpec = ModelInputSpec(),
    val tiling: ModelTilingSpec = ModelTilingSpec(),
    val files: ModelFiles? = null,
    val models: List<ModelVariant> = emptyList(),
    val matting: MattingSpec? = null,
    val author: ModelAuthor? = null,
    val repository: String? = null,
    val license: String? = null,
    val weightPrecision: String? = null,
    val params: List<ModelParamSpec> = emptyList(),
)

@Serializable
data class MattingSpec(
    val size: Int = 0,
    val mean: List<Float> = listOf(0.485f, 0.456f, 0.406f),
    val std: List<Float> = listOf(0.229f, 0.224f, 0.225f),
    val output: Int = 0,
    val invert: Boolean = false,
)

@Serializable
data class ModelVariant(
    val id: String? = null,
    val name: String? = null,
    val scale: Int? = null,
    val input: ModelInputSpec? = null,
    val tiling: ModelTilingSpec? = null,
    val files: ModelFiles? = null,
    val weightPrecision: String? = null,
    val params: List<ModelParamSpec> = emptyList(),
)

@Serializable
data class ModelInputSpec(
    val layout: String = "NCHW",
    val dtype: String = "float32",
    val range: String = "0-1",
    val channels: Int = 3,
    val dynamic: Boolean = true,
)

@Serializable
data class ModelTilingSpec(
    val tileSize: Int = 0,
    val overlap: Int = 0,
    val align: Int = 8,
)

@Serializable
data class ModelFiles(
    val model: String,
    val external: List<String> = emptyList(),
    val weights: String? = null,
)

@Serializable
data class ModelAuthor(
    val name: String = "",
    val github: String = "",
)

@Serializable
data class ModelParamSpec(
    val key: String,
    val label: String,
    val type: String = "float",
    val min: Float? = null,
    val max: Float? = null,
    val step: Float? = null,
    val default: JsonElement? = null,
)

object ModelManifestCodec {

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun decode(text: String): ModelManifest? = runCatching {
        json.decodeFromString(ModelManifest.serializer(), text)
    }.getOrNull()

    fun encode(manifest: ModelManifest): String =
        json.encodeToString(ModelManifest.serializer(), manifest)
}
