package westgerani.kestgmrany.sugarandsalt.ui.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

@Stable
class ImageToolsState {
    var open by mutableStateOf(false)
}

val LocalImageToolsState = staticCompositionLocalOf { ImageToolsState() }
