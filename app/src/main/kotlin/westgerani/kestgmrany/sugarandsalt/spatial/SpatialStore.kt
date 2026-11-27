package westgerani.kestgmrany.sugarandsalt.spatial

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File

internal object SpatialStore {

    private const val PREFS_NAME = "spatial_background"
    private const val KEY_ACTIVE = "active"
    private const val KEY_PAN = "pan_scale"
    private const val KEY_SPATIAL = "spatial_enabled"

    private var revisionState by mutableIntStateOf(0)

    val revision: Int get() = revisionState

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun dir(context: Context, key: String): File = File(SpatialDepth.cacheRoot(context), key)

    fun layersDir(context: Context, key: String): File =
        SpatialLayers.layersDir(dir(context, key))

    fun items(context: Context): List<SpatialDepth.SpatialCandidate> =
        SpatialDepth.listCandidates(context)

    fun active(context: Context): String =
        prefs(context).getString(KEY_ACTIVE, "").orEmpty()

    fun activeDir(context: Context): File? {
        val key = active(context)
        return if (key.isEmpty()) null else dir(context, key)
    }

    fun setActive(context: Context, key: String) {
        prefs(context).edit().putString(KEY_ACTIVE, key).commit()
        revisionState++
    }

    fun clearActive(context: Context) {
        prefs(context).edit().putString(KEY_ACTIVE, "").commit()
        revisionState++
    }

    fun hasLayers(context: Context, key: String): Boolean =
        SpatialLayers.hasLayers(dir(context, key))

    fun touch() {
        revisionState++
    }

    fun hasDepth(context: Context, key: String): Boolean =
        File(dir(context, key), "depth.png").isFile

    fun deleteDepth(context: Context, key: String) {
        runCatching {
            val d = dir(context, key)
            File(d, "depth.png").delete()
            File(d, "meta.json").delete()
            File(d, "mask.png").delete()
            SpatialLayers.layersDir(d).deleteRecursively()
        }
        revisionState++
    }

    fun add(context: Context, uri: Uri): String? = runCatching {
        val key = SpatialDepth.cacheKey(context, uri)
        SpatialDepth.ensureSource(context, uri, dir(context, key))
        prefs(context).edit().putString(KEY_ACTIVE, key).commit()
        revisionState++
        key
    }.getOrNull()

    fun delete(context: Context, key: String) {
        runCatching { dir(context, key).deleteRecursively() }
        if (active(context) == key) {
            prefs(context).edit().putString(KEY_ACTIVE, "").commit()
        }
        revisionState++
    }

    fun clearAll(context: Context): Int {
        val count = SpatialDepth.clearAll(context)
        revisionState++
        return count
    }

    fun panScale(context: Context): Float =
        prefs(context).getFloat(KEY_PAN, 1f).coerceIn(0.5f, 1.5f)

    fun setPanScale(context: Context, value: Float) {
        prefs(context).edit().putFloat(KEY_PAN, value.coerceIn(0.5f, 1.5f)).commit()
        revisionState++
    }

    fun spatialEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SPATIAL, true)

    fun setSpatialEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_SPATIAL, value).commit()
        revisionState++
    }

    fun generateDepth(
        context: Context,
        key: String,
        shortSide: Int,
        force: Boolean = false,
    ): SpatialDepth.Result {
        val source = SpatialDepth.sourceFile(dir(context, key))
        require(source.isFile) { "缺少原图" }
        return SpatialDepth.generate(context, Uri.fromFile(source), shortSide, force)
    }

    fun generateLayers(
        context: Context,
        key: String,
        force: Boolean = false,
    ): SpatialLayers.Result {
        val source = SpatialDepth.sourceFile(dir(context, key))
        require(source.isFile) { "缺少原图" }
        return SpatialLayers.generate(context, dir(context, key), Uri.fromFile(source), force)
    }
}
