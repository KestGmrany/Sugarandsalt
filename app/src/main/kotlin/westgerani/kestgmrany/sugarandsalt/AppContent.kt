package westgerani.kestgmrany.sugarandsalt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import westgerani.kestgmrany.sugarandsalt.navigation.CrossActivityTransition
import westgerani.kestgmrany.sugarandsalt.navigation.Navigator
import westgerani.kestgmrany.sugarandsalt.navigation.Route
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.HomeOutline
import top.yukonga.miuix.kmp.icon.glass.Processor
import top.yukonga.miuix.kmp.icon.glass.SettingsOutline
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import westgerani.kestgmrany.sugarandsalt.ui.background.BackgroundPage
import westgerani.kestgmrany.sugarandsalt.ui.model.ModelDetailPage
import westgerani.kestgmrany.sugarandsalt.ui.model.ModelPage
import westgerani.kestgmrany.sugarandsalt.ui.processing.ProcessingPage
import westgerani.kestgmrany.sugarandsalt.ui.processing.ToolDetailPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.AboutPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.NcnnSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.OnnxSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.ThemeSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.settings.SettingsPage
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
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import westgerani.kestgmrany.sugarandsalt.ui.component.FloatingBottomBar
import westgerani.kestgmrany.sugarandsalt.ui.component.FloatingBottomBarItem
import westgerani.kestgmrany.sugarandsalt.ui.isInDarkTheme
import westgerani.kestgmrany.sugarandsalt.utils.LocalAppPageInsets
import westgerani.kestgmrany.sugarandsalt.utils.LocalTopAppBarTitleAlpha
import westgerani.kestgmrany.sugarandsalt.utils.rememberAppPageInsets
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import westgerani.kestgmrany.sugarandsalt.utils.shouldExpandNavigationRail
import westgerani.kestgmrany.sugarandsalt.utils.shouldShowSplitPane

private object UIConstants {
    const val MAIN_PAGE_INDEX = 0
    const val MODEL_PAGE_INDEX = 1
    const val PAGE_COUNT = 3

    val PAGE_TITLES = listOf("首页", "模型", "设置")
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator found!") }
val LocalIsWideScreen = staticCompositionLocalOf { false }
val LocalMainPagerState = staticCompositionLocalOf<MainPagerState> { error("LocalMainPagerState not provided") }

@Composable
fun AppContent(
    padding: PaddingValues,
) {
    val appState = LocalAppState.current

    val pagerState = rememberPagerState(pageCount = { UIConstants.PAGE_COUNT })
    val mainPagerState = rememberMainPagerState(pagerState)
    LaunchedEffect(mainPagerState.pagerState.currentPage) {
        mainPagerState.syncPage()
    }

    val backStack = rememberNavBackStack<Route>(Route.Main)
    val navigator = remember { Navigator(backStack) }

    val isOs4Theme = appState.miuixUiVersion == 1

    val navigationItems = remember(isOs4Theme) {
        listOf(
            NavigationItem(UIConstants.PAGE_TITLES[0], if (isOs4Theme) MiuixIcons.Glass.HomeOutline else Icons.Rounded.Home),
            NavigationItem(UIConstants.PAGE_TITLES[1], if (isOs4Theme) MiuixIcons.Glass.Processor else Icons.Rounded.Memory),
            NavigationItem(UIConstants.PAGE_TITLES[2], if (isOs4Theme) MiuixIcons.Glass.SettingsOutline else Icons.Rounded.Settings),
        )
    }

    MainScreenBackHandler(mainPagerState, navigator)

    val isWideScreen = shouldShowSplitPane()

    val useGlassSidebar = isWideScreen && appState.miuixUiVersion == 1
    val expandRail = shouldExpandNavigationRail()
    val glassRailState = rememberGlassNavigationRailState(initialExpanded = expandRail)
    LaunchedEffect(expandRail) {
        glassRailState.expanded = expandRail
    }
    val topAppBarTitleAlpha: () -> Float = remember(useGlassSidebar, glassRailState) {
        if (useGlassSidebar) {
            { glassRailState.progress }
        } else {
            { 1f }
        }
    }
    val railBackdrop = if (useGlassSidebar) rememberBlurBackdrop() else null
    val pageInsets = rememberAppPageInsets(
        hostPadding = padding,
        startAlreadyReserved = isWideScreen && !useGlassSidebar,
        overlayStart = {
            if (useGlassSidebar) {
                (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * glassRailState.progress
            } else {
                0.dp
            }
        },
    )

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalMainPagerState provides mainPagerState,
        LocalIsWideScreen provides isWideScreen,
        LocalAppPageInsets provides pageInsets,
        LocalTopAppBarTitleAlpha provides topAppBarTitleAlpha,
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
                blockInputDuringTransition = true,

                backdropColor = backdropColor,
            )
        }

        val swipeBackDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
            NavSwipeDirection.RightToLeft
        } else {
            NavSwipeDirection.LeftToRight
        }

        val navTransition = if (isCrossActivityStyle) CrossActivityTransition else NavTransitions.MiuixDefault

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen && !useGlassSidebar) {
                PersistentNavigationRail(
                    navigationItems = navigationItems,
                    mainPagerState = mainPagerState,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(if (useGlassSidebar) Modifier.background(backdropColor) else Modifier)
                    .then(if (isWideScreen) Modifier.clipToBounds() else Modifier),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (railBackdrop != null) Modifier.layerBackdrop(railBackdrop) else Modifier),
                ) {
                    AppNavHost(
                        backStack = backStack,
                        navigator = navigator,
                        transition = navTransition,
                        effects = effects,
                        swipeBackDirection = swipeBackDirection,
                        padding = padding,
                        navigationItems = navigationItems,
                        mainPagerState = mainPagerState,
                    )
                }
                if (useGlassSidebar) {
                    GlassNavigationRailHost(
                        navigationItems = navigationItems,
                        mainPagerState = mainPagerState,
                        backdrop = railBackdrop,
                        state = glassRailState,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .windowInsetsPadding(pageInsets.windowInsets),
                    )
                }
            }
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
    navigationItems: List<NavigationItem>,
    mainPagerState: MainPagerState,
) {
    NavDisplay(
        backStack = backStack,
        onBack = { navigator.pop() },
        transition = transition,
        effects = effects,
    ) {
        entry<Route.Main>(swipeDismiss = NavSwipeDirection.None) {
            Home(
                padding = padding,
                navigationItems = navigationItems,
                mainPagerState = mainPagerState,
            )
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
        entry<Route.Tool>(swipeDismiss = swipeBackDirection) { route ->
            ToolDetailPage(
                toolId = route.id,
                padding = padding,
            )
        }
        entry<Route.Background>(swipeDismiss = swipeBackDirection) {
            BackgroundPage(padding = padding)
        }
        entry<Route.About>(swipeDismiss = swipeBackDirection) {
            AboutPage(padding = padding)
        }
        entry<Route.ThemeSettings>(swipeDismiss = swipeBackDirection) {
            ThemeSettingsPage(padding = padding)
        }
    }
}

@Composable
private fun GlassNavigationRailHost(
    navigationItems: List<NavigationItem>,
    mainPagerState: MainPagerState,
    backdrop: LayerBackdrop?,
    state: GlassNavigationRailState,
    modifier: Modifier = Modifier,
) {
    val navigator = LocalNavigator.current
    GlassNavigationRail(
        items = remember(navigationItems) {
            navigationItems.map { GlassNavigationItem(icon = it.icon, label = it.label) }
        },
        selectedIndex = mainPagerState.selectedPage,
        onSelect = { index ->
            navigator.popUntil { it is Route.Main }
            mainPagerState.animateToPage(index)
        },
        backdrop = backdrop,
        modifier = modifier,
        state = state,
        defaultWindowInsetsPadding = false,
    )
}

@Composable
private fun PersistentNavigationRail(
    navigationItems: List<NavigationItem>,
    mainPagerState: MainPagerState,
) {
    val navigator = LocalNavigator.current
    val page = mainPagerState.selectedPage
    val expandRail = shouldExpandNavigationRail()
    val railState = rememberNavigationRailState(
        initialValue = if (expandRail) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
    )
    LaunchedEffect(expandRail) {
        if (expandRail) railState.expand() else railState.collapse()
    }
    NavigationRail(
        state = railState,
    ) {
        navigationItems.forEachIndexed { index, item ->
            NavigationRailItem(
                selected = page == index,
                onClick = {
                    navigator.popUntil { it is Route.Main }
                    mainPagerState.animateToPage(index)
                },
                icon = item.icon,
                label = item.label,
            )
        }
    }
}

@Composable
private fun Home(
    padding: PaddingValues,
    navigationItems: List<NavigationItem>,
    mainPagerState: MainPagerState,
) {
    val isWideScreen = LocalIsWideScreen.current
    val layoutDirection = LocalLayoutDirection.current
    val snackbarHostState = remember { SnackbarHostState() }
    val pagerContent = remember(snackbarHostState, mainPagerState.pagerState) {
        movableContentOf<PaddingValues, Modifier> { pagerPadding, pagerModifier ->
            AppPager(
                snackbarHostState = snackbarHostState,
                padding = pagerPadding,
                pagerState = mainPagerState.pagerState,
                modifier = pagerModifier,
            )
        }
    }
    Scaffold(
        snackbarHost = {
            if (isWideScreen) {
                SnackbarHost(state = snackbarHostState)
            }
        },
    ) {
        if (isWideScreen) {
            WideScreenContent(
                layoutDirection = layoutDirection,
                pagerContent = pagerContent,
            )
        } else {
            CompactScreenLayout(
                navigationItems = navigationItems,
                snackbarHostState = snackbarHostState,
                padding = padding,
                mainPagerState = mainPagerState,
                pagerContent = pagerContent,
            )
        }
    }
}

@Composable
private fun WideScreenContent(
    layoutDirection: LayoutDirection,
    pagerContent: @Composable (PaddingValues, Modifier) -> Unit,
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize(),
        contentWindowInsets =
        WindowInsets.systemBars.union(
            WindowInsets.displayCutout.exclude(
                WindowInsets.displayCutout.only(WindowInsetsSides.Start),
            ),
        ),
    ) { padding ->
        pagerContent(
            PaddingValues(top = padding.calculateTopPadding()),
            Modifier
                .imePadding()
                .padding(end = padding.calculateEndPadding(layoutDirection)),
        )
    }
}

@Composable
private fun CompactScreenLayout(
    navigationItems: List<NavigationItem>,
    snackbarHostState: SnackbarHostState,
    padding: PaddingValues,
    mainPagerState: MainPagerState,
    pagerContent: @Composable (PaddingValues, Modifier) -> Unit,
) {
    val appState = LocalAppState.current
    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
    val blurActive = isRuntimeShaderSupported()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (appState.miuixUiVersion == 1) {
                val glassItems = remember(navigationItems) {
                    navigationItems.map { GlassNavigationItem(icon = it.icon, label = it.label) }
                }
                GlassNavigationBar(
                    items = glassItems,
                    selectedIndex = mainPagerState.selectedPage,
                    onSelect = { mainPagerState.animateToPage(it) },
                    backdrop = if (blurActive) backdrop else null,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
            } else {
                NavigationBar(
                    navigationItems = navigationItems,
                    mainPagerState = mainPagerState,
                    backdrop = backdrop,
                    modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
                )
            }
        },
        snackbarHost = {
            SnackbarHost(state = snackbarHostState)
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            pagerContent(
                innerPadding,
                Modifier
                    .padding(
                        top = padding.calculateTopPadding(),
                        start = padding.calculateStartPadding(LocalLayoutDirection.current),
                        end = padding.calculateEndPadding(LocalLayoutDirection.current),
                    )
                    .imePadding(),
            )
        }
    }
}

@Composable
private fun NavigationBar(
    navigationItems: List<NavigationItem>,
    mainPagerState: MainPagerState,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        FloatingBottomBar(
            selectedIndex = { mainPagerState.selectedPage },
            onSelected = { mainPagerState.animateToPage(it) },
            tabsCount = navigationItems.size,
        ) {
            navigationItems.forEachIndexed { index, item ->
                FloatingBottomBarItem(
                    onClick = { mainPagerState.animateToPage(index) },
                    modifier = Modifier.defaultMinSize(minWidth = 76.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                    )
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
        }
    }
}

@Composable
fun AppPager(
    snackbarHostState: SnackbarHostState,
    padding: PaddingValues,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )
    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = UIConstants.PAGE_COUNT,
        modifier = modifier.pagerGestureOverride(
            pagerState = pagerState,
            flingBehavior = flingBehavior,
            mode = PagerInterceptionMode.CrossAxis,
            enabled = true,
        ),
        userScrollEnabled = false,
        pageNestedScrollConnection = PagerGestureNestedScrollConnection,
        verticalAlignment = Alignment.Top,
        flingBehavior = flingBehavior,
        pageContent = { page ->
            when (page) {
                UIConstants.MAIN_PAGE_INDEX -> ProcessingPage(padding = padding)
                UIConstants.MODEL_PAGE_INDEX -> ModelPage(padding = padding)
                else -> SettingsPage(padding = padding)
            }
        },
    )
}

@Composable
private fun MainScreenBackHandler(
    mainState: MainPagerState,
    navigator: Navigator,
) {
    val isPagerBackHandlerEnabled by remember {
        derivedStateOf {
            navigator.current() is Route.Main && navigator.backStackSize() == 1 && mainState.selectedPage != 0
        }
    }

    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = {
            mainState.animateToPage(0)
        },
    )
}

@Stable
class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return

        navJob?.cancel()

        selectedPage = targetIndex
        isNavigating = true

        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                pagerState.springAnimateToPage(targetIndex)
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): MainPagerState = remember(pagerState, coroutineScope) {
    MainPagerState(pagerState, coroutineScope)
}
