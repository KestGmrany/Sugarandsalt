package westgerani.kestgmrany.sugarandsalt.spatial

import android.graphics.Bitmap
import kotlin.math.ceil
import kotlin.math.floor

internal object SpatialResample {

    const val MAX_DECODE_PX = 8_000_000L

    fun bitmap(src: Bitmap, tw: Int, th: Int, cubic: Boolean = true, recycleSrc: Boolean = true): Bitmap {
        val sw = src.width
        val sh = src.height
        if (sw == tw && sh == th) return src

        val px = IntArray(sw * sh)
        src.getPixels(px, 0, sw, 0, 0, sw, sh)
        if (recycleSrc) src.recycle()

        val tapsX = buildTaps(sw, tw, cubic)
        val mid = IntArray(tw * sh)
        for (y in 0 until sh) {
            val srcRow = y * sw
            val dstRow = y * tw
            for (x in 0 until tw) {
                val t = tapsX[x]
                var a = 0f; var r = 0f; var g = 0f; var b = 0f
                val w = t.w
                var i = 0
                while (i < w.size) {
                    val c = px[srcRow + t.start + i]
                    val wt = w[i]
                    a += ((c ushr 24) and 0xFF) * wt
                    r += ((c shr 16) and 0xFF) * wt
                    g += ((c shr 8) and 0xFF) * wt
                    b += (c and 0xFF) * wt
                    i++
                }
                mid[dstRow + x] = (q(a) shl 24) or (q(r) shl 16) or (q(g) shl 8) or q(b)
            }
        }

        val tapsY = buildTaps(sh, th, cubic)
        val out = IntArray(tw * th)
        for (j in 0 until th) {
            val t = tapsY[j]
            val dstRow = j * tw
            for (x in 0 until tw) {
                var a = 0f; var r = 0f; var g = 0f; var b = 0f
                val w = t.w
                var i = 0
                while (i < w.size) {
                    val c = mid[(t.start + i) * tw + x]
                    val wt = w[i]
                    a += ((c ushr 24) and 0xFF) * wt
                    r += ((c shr 16) and 0xFF) * wt
                    g += ((c shr 8) and 0xFF) * wt
                    b += (c and 0xFF) * wt
                    i++
                }
                out[dstRow + x] = (q(a) shl 24) or (q(r) shl 16) or (q(g) shl 8) or q(b)
            }
        }

        return Bitmap.createBitmap(out, tw, th, Bitmap.Config.ARGB_8888)
    }

    private fun q(v: Float): Int {
        val i = (v + 0.5f).toInt()
        return if (i < 0) 0 else if (i > 255) 255 else i
    }

    private class Taps(val start: Int, val w: FloatArray)

    private fun buildTaps(srcLen: Int, dstLen: Int, cubic: Boolean): Array<Taps> {
        val support = if (cubic) 2f else 1f
        val scale = srcLen.toFloat() / dstLen
        val fs = if (scale > 1f) scale else 1f
        val sup = support * fs
        val out = arrayOfNulls<Taps>(dstLen)
        var i = 0
        while (i < dstLen) {
            val center = (i + 0.5f) * scale
            var lo = floor(center - sup).toInt()
            var hi = ceil(center + sup).toInt()
            lo = lo.coerceIn(0, srcLen - 1)
            hi = hi.coerceIn(lo + 1, srcLen)
            val n = hi - lo
            val w = FloatArray(n)
            var sum = 0f
            var k = 0
            while (k < n) {
                val d = (lo + k + 0.5f - center) / fs
                val v = kernel(d, cubic)
                w[k] = v
                sum += v
                k++
            }
            if (sum > 1e-6f) {
                k = 0
                while (k < n) { w[k] /= sum; k++ }
            } else {
                k = 0
                while (k < n) { w[k] = 1f / n; k++ }
            }
            out[i] = Taps(lo, w)
            i++
        }
        @Suppress("UNCHECKED_CAST")
        return out as Array<Taps>
    }

    private fun kernel(d: Float, cubic: Boolean): Float {
        val x = if (d < 0f) -d else d
        if (!cubic) return if (x >= 1f) 0f else 1f - x
        val a = -0.5f
        return when {
            x <= 1f -> (a + 2f) * x * x * x - (a + 3f) * x * x + 1f
            x < 2f -> a * x * x * x - 5f * a * x * x + 8f * a * x - 4f * a
            else -> 0f
        }
    }

    fun decodeSample(w: Int, h: Int): Int {
        var sample = 1
        while ((w / sample).toLong() * (h / sample) > MAX_DECODE_PX) sample = sample shl 1
        return sample
    }
}
