package westgerani.kestgmrany.sugarandsalt.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import westgerani.kestgmrany.sugarandsalt.ui.navigation.CrossActivityTransition
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Navigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.HomePage
import westgerani.kestgmrany.sugarandsalt.ui.pages.models.ModelPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.AboutPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.diagnostics.DiagnosticsLogPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.diagnostics.LogViewPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.NcnnSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.OnnxSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.OnnxModelSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.ProcessingSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.StorageUsagePage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.ThirdPartyLicensesPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.SettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.ThemeSettingsPage
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.HomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.LocalHomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.theme.isInDarkTheme
import westgerani.kestgmrany.sugarandsalt.ui.utils.LocalAppPageInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.LocalTopLayer
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayerHost
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayerState
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberAppPageInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.shouldShowSplitPane
import westgerani.kestgmrany.sugarandsalt.ui.LocalAppState

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator found!") }
val LocalIsWideScreen = staticCompositionLocalOf { false }

@Composable
fun AppContent(
    padding: PaddingValues,
) {
    val appState = LocalAppState.current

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
        val isCrossActivityStyle = appState.navTransitionStyle == 1
        val backdropColor = MiuixTheme.colorScheme.surface
        val isDarkTheme = isInDarkTheme()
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

@Composable
private fun AppNavHost(
    backStack: NavBackStack,
    navigator: Navigator,
    transition: NavTransition,
    effects: NavDisplayEffects,
    swipeBackDirection: NavSwipeDirection,
    padding: PaddingValues,
) {

    NavDisplay(
        backStack = backStack,
        onBack = { navigator.pop() },
        transition = transition,
        effects = effects,
    ) {
        entry<Route.Main>(swipeDismiss = NavSwipeDirection.None) {
            HomePage(padding = padding)
        }
        entry<Route.Models>(swipeDismiss = swipeBackDirection) {
            ModelPage(padding = padding)
        }
        entry<Route.Settings>(swipeDismiss = swipeBackDirection) {
            SettingsPage(padding = padding)
        }
        entry<Route.NcnnSettings>(swipeDismiss = swipeBackDirection) {
            NcnnSettingsPage(padding = padding)
        }
        entry<Route.OnnxSettings>(swipeDismiss = swipeBackDirection) {
            OnnxSettingsPage(padding = padding)
        }
        entry<Route.OnnxModelSettings>(swipeDismiss = swipeBackDirection) {
            OnnxModelSettingsPage(padding = padding)
        }
        entry<Route.About>(swipeDismiss = swipeBackDirection) {
            AboutPage(padding = padding)
        }
        entry<Route.ThemeSettings>(swipeDismiss = swipeBackDirection) {
            ThemeSettingsPage(padding = padding)
        }
        entry<Route.ProcessingSettings>(swipeDismiss = swipeBackDirection) {
            ProcessingSettingsPage(padding = padding)
        }
        entry<Route.StorageUsage>(swipeDismiss = swipeBackDirection) {
            StorageUsagePage(padding = padding)
        }
        entry<Route.ThirdPartyLicenses>(swipeDismiss = swipeBackDirection) {
            ThirdPartyLicensesPage(padding = padding)
        }
        entry<Route.DiagnosticsLog>(swipeDismiss = swipeBackDirection) {
            DiagnosticsLogPage(padding = padding)
        }
        entry<Route.LogView>(swipeDismiss = swipeBackDirection) { route ->
            LogViewPage(name = route.name, padding = padding)
        }
    }
}
