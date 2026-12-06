package westgerani.kestgmrany.sugarandsalt.ui.pages.home

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

@Stable
class HomeImageState {
    var uri by mutableStateOf<Uri?>(null)
    var bitmap by mutableStateOf<Bitmap?>(null)
    var decodedUri by mutableStateOf<Uri?>(null)
    var revealed by mutableStateOf(false)
    var processed by mutableStateOf(false)
    var mimeType by mutableStateOf<String?>(null)
    var mattingBase by mutableStateOf<Bitmap?>(null)
    var originalBitmap by mutableStateOf<Bitmap?>(null)
}

val LocalHomeImageState = staticCompositionLocalOf { HomeImageState() }
