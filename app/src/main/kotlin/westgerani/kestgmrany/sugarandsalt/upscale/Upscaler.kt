package westgerani.kestgmrany.sugarandsalt.upscale

import android.graphics.Bitmap

interface Upscaler : AutoCloseable {
    val scale: Int

    suspend fun upscale(source: Bitmap, onProgress: (Float) -> Unit = {}): Bitmap
}
