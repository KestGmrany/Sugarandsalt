package westgerani.kestgmrany.sugarandsalt.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import westgerani.kestgmrany.sugarandsalt.data.State

val LocalState = compositionLocalOf<State> {
    error("No State provided!")
}

val LocalUpdateState = staticCompositionLocalOf<((State) -> State) -> Unit> {
    error("No State updater provided!")
}
