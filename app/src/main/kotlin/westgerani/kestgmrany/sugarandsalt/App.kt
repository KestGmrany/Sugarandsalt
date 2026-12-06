/*
 * Copyright 2026 KestGmrany
 * Portions derived from Miuix (https://github.com/miuix-kotlin-multiplatform/miuix),
 * Copyright the Miuix authors, licensed under the Apache License, Version 2.0.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package westgerani.kestgmrany.sugarandsalt

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.data.State
import westgerani.kestgmrany.sugarandsalt.data.StateStore
import westgerani.kestgmrany.sugarandsalt.ui.navigation.AppNavHost
import westgerani.kestgmrany.sugarandsalt.ui.navigation.CrossActivityTransition
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Navigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.HomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.LocalHomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.theme.AppTheme
import westgerani.kestgmrany.sugarandsalt.ui.theme.isInDarkTheme
import westgerani.kestgmrany.sugarandsalt.ui.utils.LocalAppPageInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.LocalTopLayer
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayerHost
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayerState
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberAppPageInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.shouldShowSplitPane

val LocalIsWideScreen = staticCompositionLocalOf { false }

val LocalState = compositionLocalOf<State> {
    error("No State provided!")
}

val LocalUpdateState = staticCompositionLocalOf<((State) -> State) -> Unit> {
    error("No State updater provided!")
}

@Composable
fun App(
    padding: PaddingValues = PaddingValues(0.dp),
    onColorModeChange: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    var state by remember { mutableStateOf(StateStore.load(context)) }
    val updateState: ((State) -> State) -> Unit = remember {
        { transform -> state = transform(state) }
    }

    // Switching the app language without restarting the activity: build a configuration for
    // the requested locale and hand the resulting resources to Compose through LocalContext
    // and LocalConfiguration, so every stringResource picks them up on recomposition.
    val localizedResources = remember(context, baseConfiguration, state.language) {
        val locales = when (state.language) {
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

    LaunchedEffect(state) {
        StateStore.save(context, state)
    }

    val currentOnColorModeChange by rememberUpdatedState(onColorModeChange)
    LaunchedEffect(Unit) {
        snapshotFlow { state.colorMode }
            .drop(1)
            .collect { currentOnColorModeChange?.invoke(it) }
    }

    AppTheme(
        colorMode = state.colorMode,
    ) {
        CompositionLocalProvider(
            LocalState provides state,
            LocalUpdateState provides updateState,
            LocalSquircleEnabled provides true,
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedConfiguration,
        ) {
            AppShell(padding = padding)
        }
    }
}

@Composable
private fun AppShell(padding: PaddingValues) {
    val state = LocalState.current

    val backStack = rememberNavBackStack<Route>(Route.Main)
    val navigator = remember { Navigator(backStack) }
    val topLayerState = remember { TopLayerState() }
    val homeImageState = remember { HomeImageState() }

    val isWideScreen = shouldShowSplitPane()

    val pageInsets = rememberAppPageInsets(
        hostPadding = padding,
        startAlreadyReserved = isWideScreen,
        overlayStart = { 0.dp },
        searchTop = { 0.dp },
    )

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalIsWideScreen provides isWideScreen,
        LocalAppPageInsets provides pageInsets,
        LocalTopLayer provides topLayerState,
        LocalHomeImageState provides homeImageState,
    ) {
        val navCornerRadius = if (isWideScreen) 0.dp else rememberNavSystemCornerRadius()
        val isCrossActivityStyle = state.navTransitionStyle == 1
        val backdropColor = MiuixTheme.colorScheme.surface
        val isDarkTheme = isInDarkTheme()
        // The "cross activity" style fakes an activity-to-activity switch: a wide corner clip,
        // a stronger dim and a different transition. Plain styles keep a leading-only clip.
        val effects = remember(
            navCornerRadius,
            isCrossActivityStyle,
            backdropColor,
            isDarkTheme,
        ) {
            NavDisplayEffects(
                enableCornerClip = true,

                cornerClipRadius = if (isCrossActivityStyle && navCornerRadius <= 0.dp) 32.dp else navCornerRadius,

                cornerClipMode = if (isCrossActivityStyle) NavCornerClipMode.All else NavCornerClipMode.Leading,

                dimAmount = when {
                    isCrossActivityStyle -> if (isDarkTheme) 0.8f else 0.2f
                    else -> 0.5f
                },
                blockInputDuringTransition = false,

                backdropColor = backdropColor,
            )
        }

        val swipeBackDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
            NavSwipeDirection.RightToLeft
        } else {
            NavSwipeDirection.LeftToRight
        }

        val navTransition = if (isCrossActivityStyle) CrossActivityTransition else NavTransitions.MiuixDefault

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isWideScreen) Modifier.clipToBounds() else Modifier),
        ) {
            AppNavHost(
                backStack = backStack,
                navigator = navigator,
                transition = navTransition,
                effects = effects,
                swipeBackDirection = swipeBackDirection,
                padding = padding,
            )
            TopLayerHost(state = topLayerState)
        }
    }
}

private class LocalizedContext(
    base: Context,
    private val localizedResources: Resources,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}
