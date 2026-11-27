package westgerani.kestgmrany.sugarandsalt.spatial

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal object SpatialLayers {


    const val MAX_LAYERS = 10

    private const val SOFT_DELTA = 0.03f

    private const val BODY_DILATE = 2

    private const val FEATHER = 4

    data class Result(val dir: File, val layers: Int, val costMs: Long, val hit: Boolean)

    fun layersDir(depthDir: File): File = File(depthDir, "layers")

    private const val FORMAT_VERSION = 65

    private const val K_MIN = 0.15f

    private const val PAN_UV_X = 0.0730f
    private const val PAN_UV_Y = 0.0329f

    private const val LIM_SLOPE = 0.5f

    private const val GREY_CLOSE_R = 2

    private const val SPLIT_RATIO = 0.12f

    private const val SPLIT_MIN_AREA = 0.05f

    private const val SPLIT_EDGE_MAX = 0.15f

    private const val VALLEY_MAX = 0.30f

    private const val VALLEY_PEAK_GUARD = 3

    private const val D_ANCHOR_MIN = 0.45f

    private const val HOLE_DEPTH_GAP = 0.15f

    private const val SOFT_BAND_W = 0.12f

    private const val SOFT_BAND_MAX = 0.03f

    private const val FG_WARP_SPAN_PX = 5f

    private const val FG_EXTEND_PX = 50

    private const val EDGE_SMOOTH_SIGMA = 10f

    private const val EDGE_SMOOTH_RING_IN = 5f
    private const val EDGE_SMOOTH_RING_OUT = 10f

    private const val EDGE_SMOOTH_BOX_R = 20

    private const val DEPTH_STD_REF = 0.32f

    private const val DEPTH_RANGE_REF = 5.0f

    private const val WARP_GAIN = 0.55f

    fun hasLayers(depthDir: File): Boolean {
        val f = File(layersDir(depthDir), "meta.json")
        if (!f.isFile) return false
        return runCatching {
            org.json.JSONObject(f.readText()).optInt("version", 1) >= FORMAT_VERSION
        }.getOrDefault(false)
    }

    fun generate(ctx: Context, depthDir: File, uri: Uri, force: Boolean = false): Result {
        val outDir = layersDir(depthDir)
        val metaFile = File(outDir, "meta.json")

        if (!force && hasLayers(depthDir)) {
            val n = runCatching {
                org.json.JSONObject(metaFile.readText()).optInt("layers", MAX_LAYERS)
            }.getOrDefault(MAX_LAYERS)
            return Result(outDir, n, 0L, true)
        }
        val t0 = SystemClock.elapsedRealtime()

        val depthBmp = BitmapFactory.decodeFile(File(depthDir, "depth.png").absolutePath)
            ?: error("深度图读取失败（${depthDir}/depth.png）")
        val w = depthBmp.width
        val h = depthBmp.height
        val n = w * h
        val buf = obtainBuf(n)
        val px = buf.ints
        depthBmp.getPixels(px, 0, w, 0, 0, w, h)
        depthBmp.recycle()
        val depth = buf.depth
        for (i in 0 until n) depth[i] = (px[i] and 0xFF) / 255f

        val rgbBmp = decodeToSize(ctx, uri, w, h)
        val rgbPixels = buf.rgb
        rgbBmp.getPixels(rgbPixels, 0, w, 0, 0, w, h)

        rgbBmp.recycle()

        val depthMed = buf.tmpF
        median3(depth, depthMed, w, h)

        val filteredFull = depthMed
        val otsuFull = otsu(filteredFull)

        val hist = IntArray(256)
        for (v in filteredFull) hist[(v * 255f).toInt().coerceIn(0, 255)]++

        val tBin = (otsuFull.threshold * 255f).toInt().coerceIn(0, 255)
        val smHist = FloatArray(256)
        for (i in 0..255) {
            var acc = 0f
            var cnt = 0
            for (d in -2..2) {
                val j = i + d
                if (j in 0..255) { acc += hist[j]; cnt++ }
            }
            smHist[i] = acc / cnt
        }
        val scanLo = max(1, tBin - 40)
        val scanHi = min(254, tBin + 40)
        var kBin = scanLo
        var valley = Float.MAX_VALUE
        for (i in scanLo..scanHi) {
            if (smHist[i] < valley) { valley = smHist[i]; kBin = i }
        }

        val peakLo = run {
            var m = 0f
            for (i in 0..(kBin - VALLEY_PEAK_GUARD).coerceAtLeast(0)) if (smHist[i] > m) m = smHist[i]
            m
        }
        val peakHi = run {
            var m = 0f
            for (i in (kBin + VALLEY_PEAK_GUARD).coerceAtMost(255)..255) if (smHist[i] > m) m = smHist[i]
            m
        }
        val valleyRatio = valley / max(min(peakLo, peakHi), 1e-6f)
        val hasBody = valleyRatio <= VALLEY_MAX

        var lowCut = -1
        val otsuLow = otsu(filteredFull, toBin = tBin)

        val lowRatio = if (otsuFull.rawSep > 1e-6f) {
            otsuLow.rawSep / otsuFull.rawSep
        } else {
            0f
        }
        val lowThr = (otsuLow.threshold * 255f).toInt().coerceIn(0, 255)
        var lowNear = 0
        for (i in (lowThr + 1)..tBin) lowNear += hist[i]
        val lowNearRatio = lowNear.toFloat() / n
        if (lowRatio > SPLIT_RATIO && lowNearRatio > SPLIT_MIN_AREA) {
            val s0 = max(1, lowThr - 20)
            val s1b = min(254, lowThr + 20)
            var kb = s0
            var vv = Float.MAX_VALUE
            for (i in s0..s1b) if (smHist[i] < vv) { vv = smHist[i]; kb = i }

            val loF = kb / 255f
            val hiF = tBin / 255f
            var edgeHit = 0
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until 3) {
                    val vl = filteredFull[row + x]
                    if (vl > loF && vl <= hiF) edgeHit++
                    val vr = filteredFull[row + w - 1 - x]
                    if (vr > loF && vr <= hiF) edgeHit++
                }
            }
            val edgeRatio = edgeHit.toFloat() / (6f * h)
            if (edgeRatio < SPLIT_EDGE_MAX) {
                lowCut = kb
            }
        }

        val hasValley = valley < n * 0.01f
        var lo: Float
        var hi: Float
        if (lowCut >= 0) {
            lo = (lowCut / 255f - 0.006f).coerceIn(0f, 1f)
            hi = (lowCut / 255f + 0.012f).coerceIn(0f, 1f)
        } else if (hasValley) {
            lo = (kBin / 255f - 0.006f).coerceIn(0f, 1f)
            hi = (kBin / 255f + 0.012f).coerceIn(0f, 1f)
        } else {
            lo = otsuFull.threshold - SOFT_DELTA
            hi = otsuFull.threshold + SOFT_DELTA
        }
        if (hi <= lo + 1e-4f) {
            lo = otsuFull.threshold - SOFT_DELTA
            hi = otsuFull.threshold + SOFT_DELTA
        }

        val softAlphaRaw = buf.scratch
        if (hasBody) {
            for (i in 0 until n) softAlphaRaw[i] = ((depthMed[i] - lo) / (hi - lo)).coerceIn(0f, 1f)
        } else {

            java.util.Arrays.fill(softAlphaRaw, 0f)
        }
        val softAlpha = grayDilate(softAlphaRaw, w, h, BODY_DILATE, buf.alpha, buf.kBg)

        val solidCore = buf.bool
        for (i in 0 until n) solidCore[i] = softAlpha[i] > 0f
        erodeBool(solidCore, w, h, 2)
        for (i in 0 until n) if (solidCore[i]) softAlpha[i] = 1f

        val bodyMask = buf.bodyMask
        for (i in 0 until n) bodyMask[i] = softAlpha[i] > 1e-3f

        val fillRegion = buf.fillRegion
        fillHoles(bodyMask, w, h, fillRegion, buf.bytes, buf.ints)

        dropFarHoles(
            fillRegion, bodyMask, depthMed, w, h, HOLE_DEPTH_GAP, buf.bytes, buf.ints,
        )

        var fgPx = 0
        var fgSum = 0.0
        var fgSq = 0.0
        var bgSum = 0.0
        var bgSq = 0.0
        var bgMin = 1f
        var bgMax = 0f
        for (i in 0 until n) {
            val d = depthMed[i]
            if (bodyMask[i]) {
                fgPx++
                fgSum += d
                fgSq += d.toDouble() * d
            } else {
                bgSum += d
                bgSq += d.toDouble() * d
                if (d < bgMin) bgMin = d
                if (d > bgMax) bgMax = d
            }
        }
        val bgPx = n - fgPx
        val fgRatio = fgPx.toFloat() / n
        val fgSpread = stdOf(fgSum, fgSq, fgPx)
        val bgSpread = stdOf(bgSum, bgSq, bgPx)
        val bgRange = bgMax - bgMin
        val separation = otsuFull.separation
        val band = hi - lo

        var softBandPx = 0
        for (i in 0 until n) {
            val d = depthMed[i]
            if (d > lo && d < lo + SOFT_BAND_W) softBandPx++
        }
        var perim = 0
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val i = row + x
                if (!bodyMask[i]) continue
                if (x == 0 || x == w - 1 || y == 0 || y == h - 1) {
                    perim++
                } else if (!bodyMask[i - 1] || !bodyMask[i + 1] ||
                    !bodyMask[i - w] || !bodyMask[i + w]
                ) {
                    perim++
                }
            }
        }
        val softBandNorm = if (perim > 0) softBandPx.toFloat() / perim / min(w, h) else 0f

        val bgLayerCount = 0
        val fgLayerCount = 1
        val layerCount = 2

        var bodyDepthSum = 0.0
        var bodyCount = 0
        for (i in 0 until n) {
            if (bodyMask[i]) { bodyDepthSum += depthMed[i]; bodyCount++ }
        }
        val bodyDepthMean = if (bodyCount > 0) bodyDepthSum / bodyCount else 1.0

        outDir.mkdirs()

        runCatching {
            val mb = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val mp = buf.ints
            for (i in 0 until n) {
                val a = (softAlpha[i] * 255f).toInt().coerceIn(0, 255)
                mp[i] = (0xFF shl 24) or (a shl 16) or (a shl 8) or a
            }
            mb.setPixels(mp, 0, w, 0, 0, w, h)
            FileOutputStream(File(depthDir, "mask.png")).use {
                mb.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            mb.recycle()
        }

        var holeCount = 0
        val baseFill = buf.baseFill
        System.arraycopy(rgbPixels, 0, baseFill, 0, n)
        val baseHole = buf.bytes
        for (i in 0 until n) {
            if (fillRegion[i]) { holeCount++; baseHole[i] = 255.toByte() } else baseHole[i] = 0
        }
        if (holeCount > 0) SpatialInpaint.fill(baseFill, baseHole, w, h)

        val layerMeta = JSONArray()
        for (layer in 0 until layerCount) {
            val isBase = layer == 0
            val out = buf.ints
            for (i in 0 until n) {
                val rgb = if (isBase) baseFill[i] else rgbPixels[i]
                val a: Float = if (isBase) 1f else softAlpha[i]
                out[i] = if (a > 0f) {
                    ((a * 255f).toInt().coerceIn(0, 255) shl 24) or (rgb and 0x00FFFFFF)
                } else {
                    0
                }
            }

            if (!isBase) {
                val maskCover = buf.bytes
                for (i in 0 until n) {
                    maskCover[i] = if (((out[i] ushr 24) and 0xFF) > 0) 255.toByte() else 0
                }
                val soft = featherBox(maskCover, w, h, FEATHER)
                for (i in 0 until n) {
                    val a0 = (out[i] ushr 24) and 0xFF
                    if (a0 == 0) continue
                    val a = a0 * (soft[i].toInt() and 0xFF) / 255
                    out[i] = (a shl 24) or (out[i] and 0x00FFFFFF)
                }
            }

            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.setPixels(out, 0, w, 0, 0, w, h)
            FileOutputStream(File(outDir, "layer$layer.png")).use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bmp.recycle()
            layerMeta.put(
                JSONObject()
                    .put("index", layer)

                    .put("depthMean", if (isBase) 0.0 else bodyDepthMean)
                    .put("pixels", if (isBase) n else bodyCount)

                    .put("fg", if (isBase) 0 else 1),
            )
        }

        val tField = SystemClock.elapsedRealtime()
        val limX = LIM_SLOPE / PAN_UV_X / w
        val limY = LIM_SLOPE / PAN_UV_Y / h

        var dSum = 0.0
        var dSq = 0.0
        for (i in 0 until n) {
            val v = depthMed[i]
            dSum += v
            dSq += v.toDouble() * v
        }
        val depthStd = stdOf(dSum, dSq, n)
        val scaleByStd = (depthStd / DEPTH_STD_REF).coerceIn(0.3f, 1f)

        val depthRange = runCatching {
            val j = JSONObject(File(depthDir, "meta.json").readText())
            (j.optDouble("depthMax", 0.0) - j.optDouble("depthMin", 0.0)).toFloat()
        }.getOrDefault(0f)
        val scaleByRange = if (depthRange > 0.1f) {
            (depthRange / DEPTH_RANGE_REF).coerceIn(0.3f, 1f)
        } else {
            1f
        }

        val depthScale = min(scaleByStd, scaleByRange)

        nearestFill(depthMed, fillRegion, w, h, buf.scratch, buf.dist(), buf.near(), buf.bool)

        harmonicFill(buf.scratch, fillRegion, w, h)
        val depthBg = buf.scratch
        val dAnchorBg = percentile(depthBg, 0.95f).coerceAtLeast(D_ANCHOR_MIN)
        val kBg = buf.kBg
        for (i in 0 until n) {
            kBg[i] = K_MIN + (1f - K_MIN) * WARP_GAIN * depthScale *
                (1f - (depthBg[i] / dAnchorBg).coerceIn(0f, 1f))
        }

        greyClosing(kBg, w, h, GREY_CLOSE_R, buf.tmpF2, buf.scratch)
        limitSlope(kBg, w, h, limX, limY)

        var dAnchorFg = 0f
        var fgWarp = 1f
        var fgSpanPx = 0f
        val kFg: FloatArray
        if (bodyCount > 64) {
            dAnchorFg = percentile(depth, 0.95f, bodyMask).coerceAtLeast(0.05f)

            val sFg = buf.scratch
            for (i in 0 until n) sFg[i] = 1f - (depthMed[i] / dAnchorFg).coerceIn(0f, 1f)

            val sLo = percentile(sFg, 0.01f, bodyMask)
            val sHi = percentile(sFg, 0.99f, bodyMask)

            fgSpanPx = ((sHi - sLo) * (1f - K_MIN) * depthScale) * PAN_UV_X * w
            fgWarp = if (fgSpanPx > 0.05f) {
                (FG_WARP_SPAN_PX / fgSpanPx).coerceIn(0.02f, 1f)
            } else {
                1f
            }

            for (i in 0 until n) {
                sFg[i] = K_MIN + (1f - K_MIN) * depthScale * fgWarp * sFg[i]
            }
            kFg = sFg

            limitSlope(kFg, w, h, limX, limY, dilateMask(bodyMask, w, h, FEATHER + 2))

            val smoothT = SystemClock.elapsedRealtime()
            val solid = buf.bool
            for (i in 0 until n) solid[i] = softAlpha[i] >= 0.9f
            val dtEdge = buf.dist()
            distToSolid(solid, dtEdge, w, h)

            val numIn = buf.tmpF
            val numOut = buf.blurNum()
            val denOut = buf.blurDen()
            val bTmp = buf.tmpF2
            for (i in 0 until n) numIn[i] = if (softAlpha[i] > 0.05f) kFg[i] else 0f
            boxBlur3(numIn, numOut, w, h, EDGE_SMOOTH_BOX_R, bTmp)
            for (i in 0 until n) numIn[i] = if (softAlpha[i] > 0.05f) 1f else 0f
            boxBlur3(numIn, denOut, w, h, EDGE_SMOOTH_BOX_R, bTmp)

            var ringPx = 0
            var denMin = 1f
            for (i in 0 until n) {
                if (softAlpha[i] <= 0.05f) continue
                val t = ((EDGE_SMOOTH_RING_OUT - dtEdge[i]) /
                    (EDGE_SMOOTH_RING_OUT - EDGE_SMOOTH_RING_IN)).coerceIn(0f, 1f)
                if (t <= 0f) continue
                val d = denOut[i]
                if (d <= 1e-3f) continue
                if (d < denMin) denMin = d
                val blurred = numOut[i] / d
                kFg[i] = kFg[i] * (1f - t) + blurred * t
                ringPx++
            }

            extendField(kFg, bodyMask, w, h, FG_EXTEND_PX, buf.dist(), buf.near())
        } else {

            kFg = kBg
        }


        runCatching {
            val db = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val dp = buf.ints
            for (i in 0 until n) {
                val r = (kBg[i] * 255f).toInt().coerceIn(0, 255)
                val g = (kFg[i] * 255f).toInt().coerceIn(0, 255)
                dp[i] = (0xFF shl 24) or (r shl 16) or (g shl 8)
            }
            db.setPixels(dp, 0, w, 0, 0, w, h)
            FileOutputStream(File(outDir, "depth.png")).use {
                db.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            db.recycle()
        }

        runCatching {
            outDir.listFiles()?.forEach { f ->
                val nm = f.name
                if (nm.startsWith("layer") && nm.endsWith(".png")) {
                    val idx = nm.removePrefix("layer").removeSuffix(".png").toIntOrNull()
                    if (idx != null && idx >= layerCount) f.delete()
                }
            }
        }

        FileOutputStream(File(outDir, "meta.json")).use {
            it.write(
                JSONObject()
                    .put("version", FORMAT_VERSION)
                    .put("layers", layerCount)
                    .put("width", w)
                    .put("height", h)

                    .put("hasBody", hasBody)
                    .put("bgLayers", bgLayerCount)
                    .put("fgLayers", fgLayerCount)
                    .put("bodyDepth", bodyDepthMean)

                    .put("bodyK", K_MIN)
                    .put("layerInfo", layerMeta)
                    .toString().toByteArray(),
            )
        }
        val costMs = SystemClock.elapsedRealtime() - t0
        return Result(outDir, layerCount, costMs, false)
    }

    private class Buf(val n: Int) {
        val ints = IntArray(n)
        val depth = FloatArray(n)
        val rgb = IntArray(n)
        val alpha = FloatArray(n)

        val kBg = FloatArray(n)

        val scratch = FloatArray(n)

        val tmpF = FloatArray(n)

        val tmpF2 = FloatArray(n)

        val bool = BooleanArray(n)

        val bytes = ByteArray(n)

        val bodyMask = BooleanArray(n)

        val fillRegion = BooleanArray(n)

        val baseFill = IntArray(n)

        var distBuf: FloatArray? = null
        var srcBuf: IntArray? = null

        private var numBuf: FloatArray? = null

        private var denBuf: FloatArray? = null

        fun dist(): FloatArray = distBuf ?: FloatArray(n).also { distBuf = it }
        fun near(): IntArray = srcBuf ?: IntArray(n).also { srcBuf = it }
        fun blurNum(): FloatArray = numBuf ?: FloatArray(n).also { numBuf = it }
        fun blurDen(): FloatArray = denBuf ?: FloatArray(n).also { denBuf = it }

        fun releaseLazy() {
            distBuf = null
            srcBuf = null
            numBuf = null
            denBuf = null
        }
    }

    private var pool: Buf? = null

    fun dropPool() {
        synchronized(this) {
            pool?.releaseLazy()
            pool = null
        }
    }


    private fun obtainBuf(n: Int): Buf = synchronized(this) {
        var cur: Buf? = pool
        if (cur != null && cur.n == n) {
            cur
        } else {

            cur?.releaseLazy()
            cur = null
            pool = null
            System.gc()
            Buf(n).also { pool = it }
        }
    }

    private fun percentile(src: FloatArray, p: Float, sample: BooleanArray? = null): Float {
        val hist = IntArray(256)
        var total = 0
        for (i in src.indices) {
            if (sample != null && !sample[i]) continue
            hist[(src[i] * 255f).toInt().coerceIn(0, 255)]++
            total++
        }
        if (total == 0) return 1f
        val target = (total * p).toInt()
        var acc = 0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= target) return i / 255f
        }
        return 1f
    }

    private fun dilateMask(src: BooleanArray, w: Int, h: Int, r: Int): BooleanArray {
        val tmp = BooleanArray(src.size)
        for (y in 0 until h) {
            val row = y * w
            var last = -1000000
            for (x in 0 until w) {
                if (src[row + x]) last = x
                if (x - last <= r) tmp[row + x] = true
            }
            last = 1000000
            for (x in w - 1 downTo 0) {
                if (src[row + x]) last = x
                if (last - x <= r) tmp[row + x] = true
            }
        }
        val out = BooleanArray(src.size)
        for (x in 0 until w) {
            var last = -1000000
            for (y in 0 until h) {
                if (tmp[y * w + x]) last = y
                if (y - last <= r) out[y * w + x] = true
            }
            last = 1000000
            for (y in h - 1 downTo 0) {
                if (tmp[y * w + x]) last = y
                if (last - y <= r) out[y * w + x] = true
            }
        }
        return out
    }

    private fun fillHoles(
        mask: BooleanArray,
        w: Int,
        h: Int,
        out: BooleanArray,
        visit: ByteArray,
        queue: IntArray,
    ) {
        val n = w * h
        java.util.Arrays.fill(visit, 0)
        var head = 0
        var tail = 0

        for (x in 0 until w) {
            val a = x
            val b = (h - 1) * w + x
            if (!mask[a] && visit[a].toInt() == 0) { visit[a] = 1; queue[tail++] = a }
            if (!mask[b] && visit[b].toInt() == 0) { visit[b] = 1; queue[tail++] = b }
        }
        for (y in 1 until h - 1) {
            val a = y * w
            val b = y * w + w - 1
            if (!mask[a] && visit[a].toInt() == 0) { visit[a] = 1; queue[tail++] = a }
            if (!mask[b] && visit[b].toInt() == 0) { visit[b] = 1; queue[tail++] = b }
        }
        while (head < tail) {
            val i = queue[head++]
            val x = i % w
            val y = i / w
            if (x > 0) {
                val j = i - 1
                if (!mask[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
            }
            if (x < w - 1) {
                val j = i + 1
                if (!mask[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
            }
            if (y > 0) {
                val j = i - w
                if (!mask[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
            }
            if (y < h - 1) {
                val j = i + w
                if (!mask[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
            }
        }
        for (i in 0 until n) out[i] = mask[i] || visit[i].toInt() == 0
    }

    private fun dropFarHoles(
        fillRegion: BooleanArray,
        bodyMask: BooleanArray,
        depth: FloatArray,
        w: Int,
        h: Int,
        gap: Float,
        visit: ByteArray,
        queue: IntArray,
    ): Int {
        val n = w * h
        java.util.Arrays.fill(visit, 0)
        var droppedPx = 0
        for (seed in 0 until n) {
            if (bodyMask[seed] || !fillRegion[seed] || visit[seed].toInt() != 0) continue

            var tail = 0
            queue[tail++] = seed
            visit[seed] = 1
            var head = 0
            var minX = w
            var maxX = 0
            var minY = h
            var maxY = 0
            while (head < tail) {
                val p = queue[head++]
                val x = p % w
                val y = p / w
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                if (x > 0) {
                    val j = p - 1
                    if (!bodyMask[j] && fillRegion[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
                }
                if (x < w - 1) {
                    val j = p + 1
                    if (!bodyMask[j] && fillRegion[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
                }
                if (y > 0) {
                    val j = p - w
                    if (!bodyMask[j] && fillRegion[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
                }
                if (y < h - 1) {
                    val j = p + w
                    if (!bodyMask[j] && fillRegion[j] && visit[j].toInt() == 0) { visit[j] = 1; queue[tail++] = j }
                }
            }

            var sumIn = 0f
            for (j in 0 until tail) sumIn += depth[queue[j]]
            val meanIn = sumIn / tail

            var sumOut = 0f
            var cntOut = 0
            val y0 = max(0, minY - 6)
            val y1 = min(h - 1, maxY + 6)
            val x0 = max(0, minX - 6)
            val x1 = min(w - 1, maxX + 6)
            for (yy in y0..y1) {
                val row = yy * w
                for (xx in x0..x1) {
                    val q = row + xx
                    if (bodyMask[q]) { sumOut += depth[q]; cntOut++ }
                }
            }
            if (cntOut < 32) continue
            if (meanIn < sumOut / cntOut - gap) {
                for (j in 0 until tail) fillRegion[queue[j]] = false
                droppedPx += tail
            }
        }
        return droppedPx
    }

    private fun chamferNearest(
        seed: BooleanArray,
        w: Int,
        h: Int,
        dist: FloatArray,
        near: IntArray,
    ) {
        val n = w * h
        for (i in 0 until n) {
            if (seed[i]) { dist[i] = 0f; near[i] = i } else { dist[i] = Float.MAX_VALUE; near[i] = -1 }
        }
        val d1 = 1f
        val d2 = 1.41421356f
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val i = row + x
                if (dist[i] == 0f) continue
                var bd = dist[i]
                var bs = near[i]
                if (x > 0) {
                    val j = i - 1
                    if (dist[j] + d1 < bd) { bd = dist[j] + d1; bs = near[j] }
                }
                if (y > 0) {
                    val up = i - w
                    if (dist[up] + d1 < bd) { bd = dist[up] + d1; bs = near[up] }
                    if (x > 0) {
                        val j = up - 1
                        if (dist[j] + d2 < bd) { bd = dist[j] + d2; bs = near[j] }
                    }
                    if (x < w - 1) {
                        val j = up + 1
                        if (dist[j] + d2 < bd) { bd = dist[j] + d2; bs = near[j] }
                    }
                }
                dist[i] = bd
                near[i] = bs
            }
        }
        for (y in h - 1 downTo 0) {
            val row = y * w
            for (x in w - 1 downTo 0) {
                val i = row + x
                if (dist[i] == 0f) continue
                var bd = dist[i]
                var bs = near[i]
                if (x < w - 1) {
                    val j = i + 1
                    if (dist[j] + d1 < bd) { bd = dist[j] + d1; bs = near[j] }
                }
                if (y < h - 1) {
                    val dn = i + w
                    if (dist[dn] + d1 < bd) { bd = dist[dn] + d1; bs = near[dn] }
                    if (x < w - 1) {
                        val j = dn + 1
                        if (dist[j] + d2 < bd) { bd = dist[j] + d2; bs = near[j] }
                    }
                    if (x > 0) {
                        val j = dn - 1
                        if (dist[j] + d2 < bd) { bd = dist[j] + d2; bs = near[j] }
                    }
                }
                dist[i] = bd
                near[i] = bs
            }
        }
    }

    private fun extendField(
        k: FloatArray,
        mask: BooleanArray,
        w: Int,
        h: Int,
        radius: Int,
        dist: FloatArray,
        src: IntArray,
    ) {
        val n = w * h
        chamferNearest(mask, w, h, dist, src)
        val r = radius.toFloat()
        for (i in 0 until n) {
            if (!mask[i] && dist[i] <= r && src[i] >= 0) k[i] = k[src[i]]
        }
    }

    private fun nearestFill(
        src: FloatArray,
        hole: BooleanArray,
        w: Int,
        h: Int,
        out: FloatArray,
        dist: FloatArray,
        near: IntArray,
        seedTmp: BooleanArray,
    ): FloatArray {
        val n = w * h
        System.arraycopy(src, 0, out, 0, n)
        for (i in 0 until n) seedTmp[i] = !hole[i]
        chamferNearest(seedTmp, w, h, dist, near)
        for (i in 0 until n) {
            if (hole[i] && near[i] >= 0) out[i] = src[near[i]]
        }
        return out
    }

    private fun relax(d: FloatArray, m: BooleanArray, w: Int, h: Int, iters: Int) {
        repeat(iters) {
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {
                    val i = row + x
                    if (!m[i]) continue
                    var s = 0f
                    var c = 0
                    if (x > 0) { s += d[i - 1]; c++ }
                    if (x < w - 1) { s += d[i + 1]; c++ }
                    if (y > 0) { s += d[i - w]; c++ }
                    if (y < h - 1) { s += d[i + w]; c++ }
                    if (c > 0) d[i] = s / c
                }
            }
            for (y in h - 1 downTo 0) {
                val row = y * w
                for (x in w - 1 downTo 0) {
                    val i = row + x
                    if (!m[i]) continue
                    var s = 0f
                    var c = 0
                    if (x > 0) { s += d[i - 1]; c++ }
                    if (x < w - 1) { s += d[i + 1]; c++ }
                    if (y > 0) { s += d[i - w]; c++ }
                    if (y < h - 1) { s += d[i + w]; c++ }
                    if (c > 0) d[i] = s / c
                }
            }
        }
    }

    private fun harmonicFill(hint: FloatArray, hole: BooleanArray, w: Int, h: Int) {
        val lvW = ArrayList<Int>()
        val lvH = ArrayList<Int>()
        val lvD = ArrayList<FloatArray>()
        val lvM = ArrayList<BooleanArray>()
        lvW.add(w); lvH.add(h); lvD.add(hint); lvM.add(hole)

        while (true) {
            val pw = lvW[lvW.size - 1]
            val ph = lvH[lvH.size - 1]
            if (pw <= 16 || ph <= 16) break
            val nw = (pw + 1) / 2
            val nh = (ph + 1) / 2
            val pd = lvD[lvD.size - 1]
            val pm = lvM[lvM.size - 1]
            val nd = FloatArray(nw * nh)
            val nm = BooleanArray(nw * nh)
            var anyFree = false
            for (y in 0 until nh) {
                for (x in 0 until nw) {
                    var sum = 0f
                    var cnt = 0
                    for (dy in 0..1) {
                        val sy = y * 2 + dy
                        if (sy >= ph) continue
                        for (dx in 0..1) {
                            val sx = x * 2 + dx
                            if (sx >= pw) continue
                            val j = sy * pw + sx
                            if (!pm[j]) { sum += pd[j]; cnt++ }
                        }
                    }
                    val i = y * nw + x
                    if (cnt > 0) {
                        nd[i] = sum / cnt
                        nm[i] = false
                        anyFree = true
                    } else {
                        nm[i] = true
                    }
                }
            }
            if (!anyFree) break
            lvW.add(nw); lvH.add(nh); lvD.add(nd); lvM.add(nm)
        }

        for (lv in lvD.size - 1 downTo 0) {
            val fw = lvW[lv]
            val fh = lvH[lv]
            val fd = lvD[lv]
            val fm = lvM[lv]
            if (lv < lvD.size - 1) {
                val cd = lvD[lv + 1]
                val cw = lvW[lv + 1]
                val ch = lvH[lv + 1]
                for (y in 0 until fh) {
                    val gy = ((y + 0.5f) * ch / fh - 0.5f).coerceIn(0f, (ch - 1).toFloat())
                    val y0 = gy.toInt().coerceIn(0, ch - 1)
                    val y1 = (y0 + 1).coerceAtMost(ch - 1)
                    val fy = gy - y0
                    val row = y * fw
                    for (x in 0 until fw) {
                        val i = row + x
                        if (!fm[i]) continue
                        val gx = ((x + 0.5f) * cw / fw - 0.5f).coerceIn(0f, (cw - 1).toFloat())
                        val x0 = gx.toInt().coerceIn(0, cw - 1)
                        val x1 = (x0 + 1).coerceAtMost(cw - 1)
                        val fx = gx - x0
                        val v00 = cd[y0 * cw + x0]
                        val v01 = cd[y0 * cw + x1]
                        val v10 = cd[y1 * cw + x0]
                        val v11 = cd[y1 * cw + x1]
                        fd[i] = (v00 * (1f - fx) + v01 * fx) * (1f - fy) +
                            (v10 * (1f - fx) + v11 * fx) * fy
                    }
                }
            }

            relax(fd, fm, fw, fh, if (lv == 0) 12 else 8)
        }
    }

    private fun median3(src: FloatArray, dst: FloatArray, w: Int, h: Int) {
        val win = FloatArray(9)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            val row = y * w
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var c = 0
                for (yy in y0..y1) {
                    val r = yy * w
                    for (xx in x0..x1) win[c++] = src[r + xx]
                }
                var i = 1
                while (i < c) {
                    val v = win[i]
                    var j = i - 1
                    while (j >= 0 && win[j] > v) { win[j + 1] = win[j]; j-- }
                    win[j + 1] = v
                    i++
                }
                dst[row + x] = win[c / 2]
            }
        }
    }

    private fun greyClosing(
        a: FloatArray,
        w: Int,
        h: Int,
        r: Int,
        out: FloatArray,
        rowTmp: FloatArray,
    ) {
        grayDilate(a, w, h, r, out, rowTmp)
        grayErode(out, w, h, r, a, rowTmp)
    }

    private fun distToSolid(solid: BooleanArray, dst: FloatArray, w: Int, h: Int) {
        val inf = 1e9f
        val n = w * h
        for (i in 0 until n) dst[i] = if (solid[i]) inf else 0f
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val i = row + x
                var v = dst[i]
                if (x > 0) { val t = dst[i - 1] + 1f; if (t < v) v = t }
                if (y > 0) { val t = dst[i - w] + 1f; if (t < v) v = t }
                dst[i] = v
            }
        }
        for (y in h - 1 downTo 0) {
            val row = y * w
            for (x in w - 1 downTo 0) {
                val i = row + x
                var v = dst[i]
                if (x < w - 1) { val t = dst[i + 1] + 1f; if (t < v) v = t }
                if (y < h - 1) { val t = dst[i + w] + 1f; if (t < v) v = t }
                dst[i] = v
            }
        }
    }

    private fun boxBlur3(
        src: FloatArray,
        dst: FloatArray,
        w: Int,
        h: Int,
        r: Int,
        tmp: FloatArray,
    ) {
        boxBlurH(src, tmp, w, h, r)
        boxBlurV(tmp, dst, w, h, r)
        boxBlurH(dst, tmp, w, h, r)
        boxBlurV(tmp, dst, w, h, r)
        boxBlurH(dst, tmp, w, h, r)
        boxBlurV(tmp, dst, w, h, r)
    }

    private fun boxBlurH(src: FloatArray, dst: FloatArray, w: Int, h: Int, r: Int) {
        val norm = 1f / (2 * r + 1)
        for (y in 0 until h) {
            val row = y * w
            var sum = 0f
            for (j in -r..r) sum += src[row + j.coerceIn(0, w - 1)]
            dst[row] = sum * norm
            for (x in 1 until w) {
                sum += src[row + (x + r).coerceAtMost(w - 1)]
                sum -= src[row + (x - r - 1).coerceAtLeast(0)]
                dst[row + x] = sum * norm
            }
        }
    }

    private fun boxBlurV(src: FloatArray, dst: FloatArray, w: Int, h: Int, r: Int) {
        val norm = 1f / (2 * r + 1)
        for (x in 0 until w) {
            var sum = 0f
            for (j in -r..r) sum += src[j.coerceIn(0, h - 1) * w + x]
            dst[x] = sum * norm
            for (y in 1 until h) {
                sum += src[(y + r).coerceAtMost(h - 1) * w + x]
                sum -= src[(y - r - 1).coerceAtLeast(0) * w + x]
                dst[y * w + x] = sum * norm
            }
        }
    }

    private fun limitSlope(
        a: FloatArray,
        w: Int,
        h: Int,
        gx: Float,
        gy: Float,
        mask: BooleanArray? = null,
    ) {
        minSweep(a, w, h, gx, gy, mask)
    }

    private fun minSweep(
        a: FloatArray,
        w: Int,
        h: Int,
        gx: Float,
        gy: Float,
        mask: BooleanArray? = null,
    ) {
        for (y in 0 until h) {
            val row = y * w
            val up = if (y > 0) row - w else -1
            for (x in 0 until w) {
                val i = row + x
                if (mask != null && !mask[i]) continue
                var v = a[i]
                if (x > 0 && (mask == null || mask[i - 1])) {
                    val t = a[i - 1] + gx
                    if (t < v) v = t
                }
                if (up >= 0 && (mask == null || mask[up + x])) {
                    val t = a[up + x] + gy
                    if (t < v) v = t
                }
                a[i] = v
            }
        }
        for (y in h - 1 downTo 0) {
            val row = y * w
            val dn = if (y < h - 1) row + w else -1
            for (x in w - 1 downTo 0) {
                val i = row + x
                if (mask != null && !mask[i]) continue
                var v = a[i]
                if (x < w - 1 && (mask == null || mask[i + 1])) {
                    val t = a[i + 1] + gx
                    if (t < v) v = t
                }
                if (dn >= 0 && (mask == null || mask[dn + x])) {
                    val t = a[dn + x] + gy
                    if (t < v) v = t
                }
                a[i] = v
            }
        }
    }

    private fun otsu(values: FloatArray, toBin: Int = 255): Otsu {
        val hist = IntArray(256)
        for (v in values) hist[(v * 255f).toInt().coerceIn(0, 255)]++
        val top = toBin.coerceIn(1, 255)
        var total = 0
        for (i in 0..top) total += hist[i]
        if (total == 0) return Otsu(0.5f, 0f, 0f)
        var sumAll = 0.0
        var sumSq = 0.0
        for (i in 0..top) {
            sumAll += i.toDouble() * hist[i]
            sumSq += i.toDouble() * i * hist[i]
        }
        val mean = sumAll / total
        val varAll = (sumSq / total - mean * mean).coerceAtLeast(1e-9)
        var sumB = 0.0
        var wB = 0
        var best = 0.0
        var threshold = top / 2
        for (i in 0..top) {
            wB += hist[i]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += i.toDouble() * hist[i]
            val mB = sumB / wB
            val mF = (sumAll - sumB) / wF
            val between = wB.toDouble() * wF * (mB - mF) * (mB - mF)
            if (between > best) {
                best = between
                threshold = i
            }
        }
        val separation = (best / (total.toDouble() * total) / varAll).toFloat().coerceIn(0f, 1f)

        val rawSep = (best / (total.toDouble() * total)).toFloat()
        return Otsu(threshold / 255f, separation, rawSep)
    }

    private data class Otsu(val threshold: Float, val separation: Float, val rawSep: Float)

    private fun grayDilate(
        src: FloatArray,
        w: Int,
        h: Int,
        r: Int,
        out: FloatArray,
        tmp: FloatArray,
    ): FloatArray {
        if (r <= 0) {
            System.arraycopy(src, 0, out, 0, w * h)
            return out
        }
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var m = 0f
                val x0 = max(0, x - r)
                val x1 = min(w - 1, x + r)
                for (k in x0..x1) {
                    val v = src[row + k]
                    if (v > m) m = v
                }
                tmp[row + x] = m
            }
        }
        for (y in 0 until h) {
            val y0 = max(0, y - r)
            val y1 = min(h - 1, y + r)
            for (x in 0 until w) {
                var m = 0f
                for (k in y0..y1) {
                    val v = tmp[k * w + x]
                    if (v > m) m = v
                }
                out[y * w + x] = m
            }
        }
        return out
    }

    private fun grayErode(
        src: FloatArray,
        w: Int,
        h: Int,
        r: Int,
        out: FloatArray,
        tmp: FloatArray,
    ): FloatArray {
        if (r <= 0) {
            System.arraycopy(src, 0, out, 0, w * h)
            return out
        }
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var m = 1f
                val x0 = max(0, x - r)
                val x1 = min(w - 1, x + r)
                for (k in x0..x1) {
                    val v = src[row + k]
                    if (v < m) m = v
                }
                tmp[row + x] = m
            }
        }
        for (y in 0 until h) {
            val y0 = max(0, y - r)
            val y1 = min(h - 1, y + r)
            for (x in 0 until w) {
                var m = 1f
                for (k in y0..y1) {
                    val v = tmp[k * w + x]
                    if (v < m) m = v
                }
                out[y * w + x] = m
            }
        }
        return out
    }

    private fun stdOf(sum: Double, sqSum: Double, count: Int): Float {
        if (count <= 0) return 0f
        val m = sum / count
        return kotlin.math.sqrt((sqSum / count - m * m).coerceAtLeast(0.0)).toFloat()
    }

    private fun erodeBool(mask: BooleanArray, w: Int, h: Int, r: Int) {
        if (r <= 0) return
        val tmp = BooleanArray(mask.size)
        for (y in 0 until h) {
            val row = y * w
            var last = -1000000
            for (x in 0 until w) {
                if (!mask[row + x]) last = x
                tmp[row + x] = x - last > r
            }
            last = 1000000
            for (x in w - 1 downTo 0) {
                if (!mask[row + x]) last = x
                if (last - x <= r) tmp[row + x] = false
            }
        }
        for (x in 0 until w) {
            var last = -1000000
            for (y in 0 until h) {
                val i = y * w + x
                if (!tmp[i]) last = y
                mask[i] = y - last > r
            }
            last = 1000000
            for (y in h - 1 downTo 0) {
                val i = y * w + x
                if (!tmp[i]) last = y
                if (last - y <= r) mask[i] = false
            }
        }
    }

    private fun featherBox(alpha: ByteArray, w: Int, h: Int, r: Int): ByteArray {
        val win = 2 * r + 1
        val tmp = IntArray(w * h)
        val out = ByteArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (x in -r..r) sum += alpha[row + x.coerceIn(0, w - 1)].toInt() and 0xFF
            for (x in 0 until w) {
                tmp[row + x] = sum / win
                sum += (alpha[row + (x + r + 1).coerceIn(0, w - 1)].toInt() and 0xFF)
                sum -= (alpha[row + (x - r).coerceIn(0, w - 1)].toInt() and 0xFF)
            }
        }
        val col = IntArray(h)
        for (x in 0 until w) {
            var sum = 0
            for (y in -r..r) sum += tmp[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                out[y * w + x] = (sum / win).toByte()
                sum += tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                sum -= tmp[(y - r).coerceIn(0, h - 1) * w + x]
            }
        }
        return out
    }

    private fun decodeToSize(ctx: Context, uri: Uri, w: Int, h: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val sample = SpatialResample.decodeSample(bounds.outWidth, bounds.outHeight)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: error("原图解码失败")
        return if (raw.width == w && raw.height == h) raw else {

            SpatialResample.bitmap(raw, w, h, cubic = true)
        }
    }
}
