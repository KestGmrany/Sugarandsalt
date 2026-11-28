package westgerani.kestgmrany.sugarandsalt.ui.home

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

@Stable
class HomeImageState {
    var uri by mutableStateOf<Uri?>(null)
    var bitmap by mutableStateOf<Bitmap?>(null)
    var decodedUri by mutableStateOf<Uri?>(null)
    var revealed by mutableStateOf(false)
    var processed by mutableStateOf(false)
    var cardBounds by mutableStateOf(Rect.Zero)
    var viewerOpen by mutableStateOf(false)
}

val LocalHomeImageState = staticCompositionLocalOf { HomeImageState() }
