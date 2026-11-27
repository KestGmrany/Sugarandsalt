package westgerani.kestgmrany.sugarandsalt.spatial

import android.content.Context
import org.json.JSONObject
import java.io.File

internal object SpatialCrop {

    const val ZOOM_MIN = 1f

    const val ZOOM_MAX = 2f

    val DEFAULT = Crop()

    data class Crop(
        val cx: Float = 0.5f,
        val cy: Float = 0.5f,
        val zoom: Float = 1f,
    )

    private const val NAME = "crop.json"

    fun fileOf(ctx: Context, key: String): File =
        File(SpatialDepth.cacheRoot(ctx), key).resolve(NAME)

    fun read(ctx: Context, key: String): Crop = runCatching {
        val f = fileOf(ctx, key)
        if (!f.isFile) return DEFAULT
        val j = JSONObject(f.readText())
        clamp(
            Crop(
                cx = j.optDouble("cx", 0.5).toFloat(),
                cy = j.optDouble("cy", 0.5).toFloat(),
                zoom = j.optDouble("zoom", 1.0).toFloat(),
            ),
        )
    }.getOrDefault(DEFAULT)

    fun write(ctx: Context, key: String, crop: Crop): Boolean = runCatching {
        val c = clamp(crop)
        val dir = File(SpatialDepth.cacheRoot(ctx), key).apply { mkdirs() }
        val out = File(dir, NAME)
        val tmp = File(dir, "$NAME.tmp")
        val json = JSONObject()
            .put("cx", c.cx.toDouble())
            .put("cy", c.cy.toDouble())
            .put("zoom", c.zoom.toDouble())
            .toString()
        tmp.writeText(json)
        if (!tmp.renameTo(out)) {
            out.writeText(json)
            tmp.delete()
        }
        true
    }.getOrDefault(false)

    fun clear(ctx: Context, key: String) {
        runCatching { fileOf(ctx, key).delete() }
    }

    fun clamp(c: Crop): Crop = Crop(
        cx = c.cx.coerceIn(0f, 1f),
        cy = c.cy.coerceIn(0f, 1f),
        zoom = c.zoom.coerceIn(ZOOM_MIN, ZOOM_MAX),
    )

    fun scaleOf(c: Crop): Float = 1f / c.zoom.coerceIn(ZOOM_MIN, ZOOM_MAX)

    fun offsetXOf(c: Crop): Float = c.cx - 0.5f / c.zoom.coerceIn(ZOOM_MIN, ZOOM_MAX)

    fun offsetYOf(c: Crop): Float = c.cy - 0.5f / c.zoom.coerceIn(ZOOM_MIN, ZOOM_MAX)
}
