package westgerani.kestgmrany.sugarandsalt.utils

import westgerani.kestgmrany.sugarandsalt.LocalAppState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

val LocalTopAppBarBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

val LocalTopAppBarTitleAlpha = staticCompositionLocalOf<() -> Float> { { 1f } }

val LocalTopAppBarCenterObstructionStart = staticCompositionLocalOf<() -> Dp> { { Dp.Unspecified } }

@Stable
class AppPageInsets(
    val windowInsets: WindowInsets,
    val safeInsets: WindowInsets,
    private val overlayStart: () -> Dp,
    val searchTop: () -> Dp,
) {
    val contentInsets: WindowInsets = object : WindowInsets {
        override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = safeInsets.getLeft(density, layoutDirection) +
            if (layoutDirection == LayoutDirection.Ltr) with(density) { overlayStart().roundToPx() } else 0

        override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = safeInsets.getRight(density, layoutDirection) +
            if (layoutDirection == LayoutDirection.Rtl) with(density) { overlayStart().roundToPx() } else 0

        override fun getTop(density: Density): Int = safeInsets.getTop(density)

        override fun getBottom(density: Density): Int = safeInsets.getBottom(density)
    }

    fun whenHidden(hidden: () -> Boolean): AppPageInsets = AppPageInsets(
        windowInsets = windowInsets,
        safeInsets = safeInsets,
        overlayStart = overlayStart.frozenWhile(hidden),
        searchTop = searchTop.frozenWhile(hidden),
    )
}

private fun (() -> Dp).frozenWhile(frozen: () -> Boolean): () -> Dp {
    val live = this
    var last = Dp.Unspecified
    return {
        val held = last
        if (frozen() && held != Dp.Unspecified) held else live().also { last = it }
    }
}

val LocalAppPageInsets = staticCompositionLocalOf {
    AppPageInsets(WindowInsets(0), WindowInsets(0), { 0.dp }, { 0.dp })
}

@Composable
fun rememberAppPageInsets(
    hostPadding: PaddingValues,
    startAlreadyReserved: Boolean,
    overlayStart: () -> Dp,
    searchTop: () -> Dp,
): AppPageInsets {
    val systemInsets = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
    return remember(systemInsets, hostPadding, startAlreadyReserved, overlayStart, searchTop) {
        val hostInsets = object : WindowInsets {
            override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = with(density) {
                hostPadding.calculateLeftPadding(layoutDirection).roundToPx()
            }

            override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = with(density) {
                hostPadding.calculateRightPadding(layoutDirection).roundToPx()
            }

            override fun getTop(density: Density): Int = with(density) { hostPadding.calculateTopPadding().roundToPx() }

            override fun getBottom(density: Density): Int = with(density) { hostPadding.calculateBottomPadding().roundToPx() }
        }
        val windowInsets = systemInsets.union(hostInsets)
        val safeInsets = if (startAlreadyReserved) {
            windowInsets.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)
        } else {
            windowInsets
        }
        AppPageInsets(windowInsets, safeInsets, overlayStart, searchTop)
    }
}

@Composable
fun Modifier.appPageHorizontalInsets(): Modifier = windowInsetsPadding(
    LocalAppPageInsets.current.contentInsets.only(WindowInsetsSides.Horizontal),
)

@Composable
fun Modifier.appPageTopBarInsets(): Modifier = appPageHorizontalInsets().windowInsetsPadding(
    LocalAppPageInsets.current.safeInsets.only(WindowInsetsSides.Top),
)

@Composable
fun Modifier.appPageSearchInsets(): Modifier {
    val searchTop = LocalAppPageInsets.current.searchTop
    return appPageHorizontalInsets().layout { measurable, constraints ->
        val top = searchTop().roundToPx().coerceIn(0, constraints.maxHeight)
        val placeable = measurable.measure(constraints.offset(vertical = -top))
        layout(placeable.width, placeable.height + top) {
            placeable.placeRelative(0, top)
        }
    }
}

@Composable
fun rememberAppSafePadding(): PaddingValues = LocalAppPageInsets.current.safeInsets.asPaddingValues()

@Composable
fun pageBottomPadding(
    outerPadding: PaddingValues = PaddingValues(0.dp),
    extraBottom: Dp = 0.dp,
): PaddingValues {
    val safePadding = rememberAppSafePadding()
    return remember(outerPadding, safePadding, extraBottom) {
        object : PaddingValues {
            override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp

            override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp

            override fun calculateTopPadding(): Dp = 0.dp

            override fun calculateBottomPadding(): Dp = maxOf(outerPadding.calculateBottomPadding(), safePadding.calculateBottomPadding()) + extraBottom
        }
    }
}

@Composable
fun Modifier.pageScrollModifiers(
    enableScrollEndHaptic: Boolean,
    showTopAppBar: Boolean,
    topAppBarScrollBehavior: ScrollBehavior,
): Modifier {
    val state = topAppBarScrollBehavior.state
    val onOffsetChanged: (Float) -> Unit = remember(state) {
        { state.overscrollOffset = it }
    }
    return this
        .then(if (enableScrollEndHaptic) Modifier.scrollEndHaptic() else Modifier)
        .overScrollVertical(onOffsetChanged = if (showTopAppBar) onOffsetChanged else null)
        .then(if (showTopAppBar) Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection) else Modifier)
        .fillMaxHeight()
}

@Composable
fun pageContentPadding(
    innerPadding: PaddingValues,
    outerPadding: PaddingValues = PaddingValues(0.dp),
    extraTop: Dp = 0.dp,
    extraStart: Dp = 0.dp,
    extraEnd: Dp = 0.dp,
    extraBottom: Dp = 0.dp,
): PaddingValues {
    val pagePadding = LocalAppPageInsets.current.contentInsets.asPaddingValues()
    return remember(innerPadding, outerPadding, pagePadding, extraTop, extraStart, extraEnd, extraBottom) {
        object : PaddingValues {
            override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = maxOf(
                innerPadding.calculateLeftPadding(layoutDirection),
                outerPadding.calculateLeftPadding(layoutDirection),
                pagePadding.calculateLeftPadding(layoutDirection),
            ) + if (layoutDirection == LayoutDirection.Ltr) extraStart else extraEnd

            override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = maxOf(
                innerPadding.calculateRightPadding(layoutDirection),
                outerPadding.calculateRightPadding(layoutDirection),
                pagePadding.calculateRightPadding(layoutDirection),
            ) + if (layoutDirection == LayoutDirection.Rtl) extraStart else extraEnd

            override fun calculateTopPadding(): Dp = maxOf(
                innerPadding.calculateTopPadding(),
                outerPadding.calculateTopPadding(),
                pagePadding.calculateTopPadding(),
            ) + extraTop

            override fun calculateBottomPadding(): Dp = maxOf(
                innerPadding.calculateBottomPadding(),
                outerPadding.calculateBottomPadding(),
                pagePadding.calculateBottomPadding(),
            ) + extraBottom
        }
    }
}

@Composable
fun AdaptiveTopAppBar(
    title: String,
    showTopAppBar: Boolean,
    isWideScreen: Boolean,
    scrollBehavior: ScrollBehavior,
    contentModifier: Modifier = Modifier,
    expandable: Boolean = !isWideScreen,
    largeTitle: String = title,
    subtitle: String = "",
    color: Color = MiuixTheme.colorScheme.surface,
    titleColor: Color = MiuixTheme.colorScheme.onSurface,
    isContentScrolled: Boolean? = null,
    titleAlpha: () -> Float = { titleColor.alpha },
    backgroundAlpha: () -> Float = { 1f },
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    val contentInsetModifier = Modifier.appPageTopBarInsets()
    if (!showTopAppBar) return
    val appState = LocalAppState.current
    val chromeTitleAlpha = LocalTopAppBarTitleAlpha.current
    val centerObstructionStart = LocalTopAppBarCenterObstructionStart.current()
    val backdrop = LocalTopAppBarBackdrop.current
    val surfaceColor = MiuixTheme.colorScheme.surface
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
    val contentScrolled by remember(scrollBehavior, isContentScrolled) {
        computedStateOf {
            isContentScrolled ?: (scrollBehavior.state.contentOffset < -1f || scrollBehavior.state.overscrollOffset < -1f)
        }
    }
    GlassTopAppBar(
        title = title,
        isContentScrolled = contentScrolled,
        contentModifier = contentModifier.then(contentInsetModifier),
        expandable = expandable,
        largeTitle = largeTitle,
        subtitle = subtitle,
        backdrop = backdrop,
        progressiveBlur = appState.blurEnabled,
        scrollBehavior = scrollBehavior,
        titleAlpha = { titleAlpha() * chromeTitleAlpha() },
        backgroundAlpha = backgroundAlpha,
        centerObstructionStart = centerObstructionStart,
        defaultWindowInsetsPadding = false,
        bandBrush = bandBrush,
        bandOverhang = GlassTopAppBarDefaults.BandOverhang,
        navigationIcon = navigationIcon,
        actions = actions,
        bottomContent = bottomContent,
    )
}

@Composable
fun rememberBlurBackdrop(): LayerBackdrop? {
    val appState = LocalAppState.current
    if (!appState.blurEnabled || !isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
}

@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    Box {
        CompositionLocalProvider(
            LocalTopAppBarBackdrop provides backdrop,
        ) {
            content()
        }
    }
}
