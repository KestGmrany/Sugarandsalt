package westgerani.kestgmrany.sugarandsalt.ui.navigation

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import westgerani.kestgmrany.sugarandsalt.ui.theme.AppTheme
import westgerani.kestgmrany.sugarandsalt.data.AppState
import westgerani.kestgmrany.sugarandsalt.data.AppStateStore
import westgerani.kestgmrany.sugarandsalt.ui.LocalAppState
import westgerani.kestgmrany.sugarandsalt.ui.LocalUpdateAppState

@Composable
fun App(
    padding: PaddingValues = PaddingValues(0.dp),
    onColorModeChange: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    var appState by remember { mutableStateOf(AppStateStore.load(context)) }
    val updateAppState: ((AppState) -> AppState) -> Unit = remember {
        { transform -> appState = transform(appState) }
    }

    val localizedResources = remember(context, baseConfiguration, appState.language) {
        val locales = when (appState.language) {
            1 -> LocaleList.forLanguageTags("zh-CN")
            2 -> LocaleList.forLanguageTags("en")
            else -> Resources.getSystem().configuration.locales
        }
        val configuration = Configuration(baseConfiguration).apply {
            setLocales(locales)
        }
        context.createConfigurationContext(configuration).resources
    }
    val localizedContext = remember(context, localizedResources) {
        LocalizedContext(context, localizedResources)
    }
    val localizedConfiguration = remember(localizedResources) {
        localizedResources.configuration
    }

    LaunchedEffect(appState) {
        AppStateStore.save(context, appState)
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
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedConfiguration,
        ) {
            AppContent(padding = padding)
        }
    }
}

private class LocalizedContext(
    base: Context,
    private val localizedResources: Resources,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}
