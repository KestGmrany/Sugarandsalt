package westgerani.kestgmrany.sugarandsalt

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
import westgerani.kestgmrany.sugarandsalt.navigation.CrossActivityTransition
import westgerani.kestgmrany.sugarandsalt.navigation.Navigator
import westgerani.kestgmrany.sugarandsalt.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.home.HomePage
import westgerani.kestgmrany.sugarandsalt.ui.model.ModelDetailPage
import westgerani.kestgmrany.sugarandsalt.ui.model.ModelPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.AboutPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.NcnnSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.OnnxSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.ProcessingSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.SettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.ThemeSettingsPage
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
import westgerani.kestgmrany.sugarandsalt.ui.home.HomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.home.ImageComparePage
import westgerani.kestgmrany.sugarandsalt.ui.home.ImageDetailPage
import westgerani.kestgmrany.sugarandsalt.ui.home.LocalHomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.home.LocalPortfolioState
import westgerani.kestgmrany.sugarandsalt.ui.home.PortfolioPage
import westgerani.kestgmrany.sugarandsalt.ui.home.PortfolioState
import westgerani.kestgmrany.sugarandsalt.ui.isInDarkTheme
import westgerani.kestgmrany.sugarandsalt.utils.LocalAppPageInsets
import westgerani.kestgmrany.sugarandsalt.utils.LocalTopLayer
import westgerani.kestgmrany.sugarandsalt.utils.TopLayerHost
import westgerani.kestgmrany.sugarandsalt.utils.TopLayerState
import westgerani.kestgmrany.sugarandsalt.utils.rememberAppPageInsets
import westgerani.kestgmrany.sugarandsalt.utils.shouldShowSplitPane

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
    val portfolioState = remember { PortfolioState() }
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
        LocalPortfolioState provides portfolioState,
    ) {

        val navCornerRadius = if (isWideScreen) 0.dp else rememberNavSystemCornerRadius()
        val isCrossActivityStyle = appState.navTransitionStyle == 1
        val blockInputDuringTransition = appState.blockInputDuringTransition
        val backdropColor = MiuixTheme.colorScheme.surface
        val isDarkTheme = isInDarkTheme()
        val effects = remember(
            navCornerRadius,
            isCrossActivityStyle,
            blockInputDuringTransition,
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
                blockInputDuringTransition = blockInputDuringTransition,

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
    val portfolioTransition = NavTransitions.expansion(containerColor = MiuixTheme.colorScheme.surface)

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
        entry<Route.ModelDetail>(swipeDismiss = swipeBackDirection) { route ->
            ModelDetailPage(
                modelId = route.id,
                padding = padding,
            )
        }
        entry<Route.NcnnSettings>(swipeDismiss = swipeBackDirection) {
            NcnnSettingsPage(padding = padding)
        }
        entry<Route.OnnxSettings>(swipeDismiss = swipeBackDirection) {
            OnnxSettingsPage(padding = padding)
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
        entry<Route.Portfolio>(
            swipeDismiss = swipeBackDirection,
            transition = portfolioTransition,
        ) {
            PortfolioPage(padding = padding)
        }
        entry<Route.ImageDetail>(swipeDismiss = swipeBackDirection) {
            ImageDetailPage(padding = padding)
        }
        entry<Route.ImageCompare>(swipeDismiss = swipeBackDirection) {
            ImageComparePage(padding = padding)
        }
    }
}
