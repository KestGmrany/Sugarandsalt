package westgerani.kestgmrany.sugarandsalt

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import westgerani.kestgmrany.sugarandsalt.ui.AppTheme

@Composable
fun App(
    padding: PaddingValues = PaddingValues(0.dp),
    onColorModeChange: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    var appState by remember { mutableStateOf(AppStateStore.load(context)) }
    val updateAppState: ((AppState) -> AppState) -> Unit = remember {
        { transform -> appState = transform(appState) }
    }

    LaunchedEffect(appState) {
        AppStateStore.save(context, appState)
    }

    LaunchedEffect(appState.language) {
        val manager = context.getSystemService(LocaleManager::class.java) ?: return@LaunchedEffect
        val locales = when (appState.language) {
            1 -> LocaleList.forLanguageTags("zh-CN")
            2 -> LocaleList.forLanguageTags("en")
            else -> LocaleList.getEmptyLocaleList()
        }
        if (manager.applicationLocales != locales) {
            AppStateStore.save(context, appState)
            manager.applicationLocales = locales
        }
    }

    val currentOnColorModeChange by rememberUpdatedState(onColorModeChange)
    LaunchedEffect(Unit) {
        snapshotFlow { appState.colorMode }
            .drop(1)
            .collect { currentOnColorModeChange?.invoke(it) }
    }

    AppTheme(
        colorMode = appState.colorMode,
    ) {
        CompositionLocalProvider(
            LocalAppState provides appState,
            LocalUpdateAppState provides updateAppState,
            LocalSquircleEnabled provides true,
        ) {
            AppContent(padding = padding)
        }
    }
}
