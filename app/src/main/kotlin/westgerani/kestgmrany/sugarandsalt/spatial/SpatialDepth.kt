package westgerani.kestgmrany.sugarandsalt.spatial

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.FloatBuffer
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal object SpatialDepth {


    private const val MODEL_ASSET = "models/dav2_small_int8.onnx"
    private const val MODEL_NAME = "dav2_small_int8.onnx"

    val SHORT_SIDES = intArrayOf(768, 896, 1024)

    private const val MULT = 14

    private val MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val STD = floatArrayOf(0.229f, 0.224f, 0.225f)

    const val SOURCE_NAME = "source"

    data class Result(val dir: File, val costMs: Long, val hitCache: Boolean)

    private val sessionLock = Any()
    private var session: OrtSession? = null

    private var sessionNnapi = false
    private var sessionIntra = 0

    fun cacheRoot(ctx: Context): File = File(ctx.filesDir, "spatial")

    internal data class SpatialCandidate(
        val key: String,

        val cover: File?,

        val hasSource: Boolean,

        val hasLayers: Boolean,

        val crop: SpatialCrop.Crop = SpatialCrop.DEFAULT,

        val aspect: Float = 1f,
    )

    fun listCandidates(ctx: Context, order: List<String> = emptyList()): List<SpatialCandidate> {
        val found = runCatching {
            cacheRoot(ctx).listFiles()
                ?.asSequence()
                ?.filter { it.isDirectory && it.name.length == 16 }
                ?.mapNotNull { dir ->
                    val source = File(dir, SOURCE_NAME).takeIf { it.isFile && it.length() > 0L }
                    val layers = File(dir, "layers")
                    val layer0 = File(layers, "layer0.png").takeIf { it.isFile }
                    val cover = source ?: layer0

                    if (cover == null && !File(dir, "depth.png").isFile) return@mapNotNull null
                    SpatialCandidate(
                        key = dir.name,
                        cover = cover,
                        hasSource = source != null,
                        hasLayers = SpatialLayers.hasLayers(dir),
                        crop = SpatialCrop.read(ctx, dir.name),
                        aspect = aspectOf(cover),
                    ) to dir.lastModified()
                }
                ?.toList()
                .orEmpty()
        }.getOrDefault(emptyList())

        if (order.isEmpty()) return found.sortedByDescending { it.second }.map { it.first }
        val rank = order.withIndex().associate { (i, k) -> k to i }

        return found
            .sortedWith(
                compareBy({ rank[it.first.key] ?: Int.MAX_VALUE }, { -it.second }),
            )
            .map { it.first }
    }

    private fun aspectOf(file: File?): Float = runCatching {
        if (file == null || !file.isFile) return 1f
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, o)
        if (o.outWidth > 0 && o.outHeight > 0) o.outWidth.toFloat() / o.outHeight else 1f
    }.getOrDefault(1f)

    fun cacheKey(ctx: Context, uri: Uri): String = sha16(ctx, uri)

    fun sourceFile(depthDir: File): File = File(depthDir, SOURCE_NAME)

    fun ensureSource(ctx: Context, uri: Uri, dir: File): File? {
        val out = File(dir, SOURCE_NAME)
        if (out.isFile && out.length() > 0L) return out
        return runCatching {
            dir.mkdirs()
            val tmp = File(dir, "$SOURCE_NAME.tmp")
            (ctx.contentResolver.openInputStream(uri)
                ?: error("openInputStream 返回 null（uri=$uri）")).use { ins ->
                FileOutputStream(tmp).use { fos -> ins.copyTo(fos, 1 shl 16) }
            }
            if (!tmp.renameTo(out)) {
                tmp.copyTo(out, overwrite = true)
                tmp.delete()
            }
            out
        }.getOrNull()
    }

    fun decodePreview(file: File, maxShort: Int = 1200): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sw = bounds.outWidth
        val sh = bounds.outHeight
        if (sw <= 0 || sh <= 0) return null
        var sample = 1
        while (min(sw, sh) / (sample * 2) >= maxShort) sample *= 2
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
    }.getOrNull()

    fun decodePreview(ctx: Context, uri: Uri, maxShort: Int = 1200): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        (ctx.contentResolver.openInputStream(uri) ?: return null).use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val sw = bounds.outWidth
        val sh = bounds.outHeight
        if (sw <= 0 || sh <= 0) return null
        var sample = 1
        while (min(sw, sh) / (sample * 2) >= maxShort) sample *= 2
        (ctx.contentResolver.openInputStream(uri) ?: return null).use {
            BitmapFactory.decodeStream(
                it, null, BitmapFactory.Options().apply { inSampleSize = sample },
            )
        }
    }.getOrNull()

        fun clearAll(ctx: Context): Int = cacheRoot(ctx).listFiles()?.count { d ->
        val depth = File(d, "depth.png")
        if (!d.isDirectory || !depth.isFile) return@count false
        depth.delete()
        File(d, "meta.json").delete()
        File(d, "mask.png").delete()
        SpatialLayers.layersDir(d).deleteRecursively()
        true
    } ?: 0

    fun generate(ctx: Context, uri: Uri, shortSide: Int = 768, force: Boolean = false): Result {
        val target = shortSide.takeIf { it in SHORT_SIDES } ?: 768
        val key = sha16(ctx, uri)
        val dir = File(cacheRoot(ctx), key)
        val depthFile = File(dir, "depth.png")
        val metaFile = File(dir, "meta.json")

        ensureSource(ctx, uri, dir)
        if (!force && depthFile.isFile && metaFile.isFile) {
            val cached = runCatching {
                JSONObject(metaFile.readText()).optInt("shortSide", 0)
            }.getOrDefault(0)
            if (cached == target) {
                return Result(dir, 0L, true)
            }
        }

        val t0 = SystemClock.elapsedRealtime()

        val src = decodeScaled(ctx, uri, target)
        val srcW = src.width
        val srcH = src.height

        val scale = target.toFloat() / min(srcW, srcH)
        var iw = max(MULT, (srcW * scale).roundToInt() / MULT * MULT)
        var ih = max(MULT, (srcH * scale).roundToInt() / MULT * MULT)

        val infer = if (iw == srcW && ih == srcH) src else {

            SpatialResample.bitmap(src, iw, ih, cubic = true)
        }

        val n = iw * ih
        val buf = obtainBuf(n)
        val pixels = buf.px
        infer.getPixels(pixels, 0, iw, 0, 0, iw, ih)
        infer.recycle()
        val chw = buf.chw
        if (chw.size != 3 * n) {
            error("NCHW 缓冲尺寸不符：${chw.size} != ${3 * n}")
        }
        for (i in 0 until n) {
            val c = pixels[i]
            chw[i] = (((c shr 16) and 0xFF) / 255f - MEAN[0]) / STD[0]
            chw[n + i] = (((c shr 8) and 0xFF) / 255f - MEAN[1]) / STD[1]
            chw[2 * n + i] = ((c and 0xFF) / 255f - MEAN[2]) / STD[2]
        }

        val env = OrtEnvironment.getEnvironment()
        val sess = ensureSession(ctx)

        val inputName = sess.inputNames.first()
        val depth: FloatArray
        var ow: Int
        var oh: Int
        OnnxTensor.createTensor(env, FloatBuffer.wrap(chw), longArrayOf(1, 3, ih.toLong(), iw.toLong()))
            .use { input ->
                sess.run(mapOf(inputName to input)).use { out ->
                    val tensor = out[0] as OnnxTensor
                    val info = tensor.info as TensorInfo
                    oh = info.shape[1].toInt()
                    ow = info.shape[2].toInt()
                    check(ow > 0 && oh > 0) { "推理输出尺寸异常：${ow}x$oh" }
                    val fb = tensor.floatBuffer
                    depth = if (ow * oh == buf.n) buf.depth else FloatArray(ow * oh)
                    fb.get(depth)
                }
            }

        var lo = Float.MAX_VALUE
        var hi = -Float.MAX_VALUE
        for (v in depth) {
            if (v < lo) lo = v
            if (v > hi) hi = v
        }
        val range = (hi - lo).takeIf { it > 1e-6f } ?: 1f

        val gray = if (ow * oh == buf.n) buf.px else IntArray(ow * oh)
        for (i in gray.indices) {
            val g = ((depth[i] - lo) / range * 255f).roundToInt().coerceIn(0, 255)
            gray[i] = (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
        val bmp = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888)
        bmp.setPixels(gray, 0, ow, 0, 0, ow, oh)

        val outW = ow
        val outH = oh
        dir.mkdirs()
        FileOutputStream(depthFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        val costMs = SystemClock.elapsedRealtime() - t0
        val meta = JSONObject()
            .put("srcW", srcW)
            .put("srcH", srcH)
            .put("shortSide", target)
            .put("inferW", iw)
            .put("inferH", ih)
            .put("outW", outW)
            .put("outH", outH)
            .put("costMs", costMs)
            .put("depthMin", lo.toDouble())
            .put("depthMax", hi.toDouble())
            .put("model", "dav2_small_int8.onnx (full int8, ort-android 1.31.0)")
            .put("createdAt", System.currentTimeMillis())
        metaFile.writeText(meta.toString())

        return Result(dir, costMs, false)
    }

    private class DepthBuf(val n: Int) {

        val px = IntArray(n)

        val chw = FloatArray(n * 3)

        val depth = FloatArray(n)
    }

    private var pool: DepthBuf? = null

    fun dropPool() {
        synchronized(this) { pool = null }
    }

    private fun obtainBuf(n: Int): DepthBuf = synchronized(this) {
        var cur: DepthBuf? = pool
        if (cur != null && cur.n == n) {
            cur
        } else {

            cur = null
            pool = null
            System.gc()
            DepthBuf(n).also { pool = it }
        }
    }


    private fun ensureSession(ctx: Context): OrtSession = synchronized(sessionLock) {
        session ?: run {
            val model = ensureModelFile(ctx)
            val env = OrtEnvironment.getEnvironment()
            val cores = Runtime.getRuntime().availableProcessors()

            val intraCpu = minOf(6, cores)

            fun build(nnapi: Boolean, intra: Int): OrtSession {
                val opts = OrtSession.SessionOptions().apply {
                    if (nnapi) addNnapi()
                    setIntraOpNumThreads(intra)
                    setInterOpNumThreads(1)
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)

                    setCPUArenaAllocator(false)
                }
                return env.createSession(model.absolutePath, opts)
            }

            val nnapi = false
            val sess = build(false, intraCpu)
            sessionNnapi = nnapi
            sessionIntra = intraCpu
            sess.also {
                session = it
            }
        }
    }

    private fun ensureModelFile(ctx: Context): File {
        val dir = File(ctx.filesDir, "models").apply { mkdirs() }
        val dst = File(dir, MODEL_NAME)
        val okMark = File(dir, "$MODEL_NAME.ok")
        if (dst.isFile && okMark.isFile && okMark.readText().trim().toLongOrNull() == dst.length()) {
            return dst
        }
        val tmp = File(dir, "$MODEL_NAME.tmp")
        ctx.assets.open(MODEL_ASSET).use { ins ->
            FileOutputStream(tmp).use { outs -> ins.copyTo(outs) }
        }
        if (dst.exists()) dst.delete()
        check(tmp.renameTo(dst)) { "模型落盘失败：${dst.absolutePath}" }
        okMark.writeText(dst.length().toString())
        return dst
    }

    private fun sha16(ctx: Context, uri: Uri): String {
        val md = MessageDigest.getInstance("SHA-256")
        val input = ctx.contentResolver.openInputStream(uri)
            ?: error("无法打开图片（openInputStream 返回 null，uri=$uri）")
        input.use { ins ->
            val buf = ByteArray(1 shl 16)
            while (true) {
                val read = ins.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        val hex = StringBuilder(64)
        for (b in md.digest()) hex.append("%02x".format(b))
        return hex.substring(0, 16)
    }

    private fun decodeScaled(ctx: Context, uri: Uri, wantShort: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = ctx.contentResolver.openInputStream(uri)
            ?: error("无法打开图片（bounds openInputStream 返回 null，uri=$uri）")
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "图片解码失败" }

        val sample = SpatialResample.decodeSample(bounds.outWidth, bounds.outHeight)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: error("图片解码失败（openInputStream 返回 null，uri=$uri）")
    }
}
