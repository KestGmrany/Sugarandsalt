package westgerani.kestgmrany.sugarandsalt.segment

import android.graphics.Bitmap
import android.graphics.RectF

data class SegmentSubject(
    val bitmap: Bitmap,
    val contours: List<FloatArray>,
    val box: RectF,
)
