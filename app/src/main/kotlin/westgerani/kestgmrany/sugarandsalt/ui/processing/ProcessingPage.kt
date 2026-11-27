package westgerani.kestgmrany.sugarandsalt.ui.processing

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalAppState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.navigation.Route
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialStore
import westgerani.kestgmrany.sugarandsalt.ui.background.SpatialBackground
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProcessingPage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val glassTopBar = LocalAppState.current.miuixUiVersion == 1
    val backdrop = rememberBlurBackdrop()
    val revision = SpatialStore.revision
    val dir = remember(revision) { SpatialStore.activeDir(context) }
    val panScale = remember(revision) { SpatialStore.panScale(context) }
    val spatial = remember(revision) { SpatialStore.spatialEnabled(context) }
    var sheetProgress by remember { mutableFloatStateOf(0f) }
    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        topBar = {
            val collapsed = sheetProgress >= 0.999f
            val blurActive = backdrop != null && collapsed
            val barColor = when {
                blurActive -> Color.Transparent
                collapsed -> MiuixTheme.colorScheme.surface
                else -> Color.Transparent
            }
            val titleAlpha = { ((sheetProgress - 0.35f) / 0.65f).coerceIn(0f, 1f) }
            val titleColor = if (glassTopBar) {
                MiuixTheme.colorScheme.onSurface
            } else {
                MiuixTheme.colorScheme.onSurface.copy(alpha = titleAlpha())
            }
            BlurredBar(backdrop, blurActive, scrollBehavior) {
                AdaptiveTopAppBar(
                    title = "砂糖と塩",
                    showTopAppBar = true,
                    isWideScreen = isWideScreen,
                    expandable = false,
                    scrollBehavior = scrollBehavior,
                    color = barColor,
                    titleColor = titleColor,
                    titleAlpha = titleAlpha,
                )
            }
        },
    ) { innerPadding ->
        val contentPadding = pageContentPadding(innerPadding, padding, isWideScreen)

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = { navigator.push(Route.Background) },
                    ),
            ) {
                SpatialBackground(
                    dir = dir,
                    panScale = panScale,
                    spatial = spatial,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - sheetProgress
                            val s = 1f + 0.05f * sheetProgress
                            scaleX = s
                            scaleY = s
                        },
                )
                if (dir == null) {
                    Text(
                        text = "长按设置背景图片",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            ProcessingToolSheet(
                backdrop = backdrop,
                tools = ProcessingTools.items,
                onToolClick = { tool -> navigator.push(Route.Tool(tool.id)) },
                bottomInset = contentPadding.calculateBottomPadding(),
                topInset = contentPadding.calculateTopPadding(),
                onExpandProgress = { sheetProgress = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(contentPadding.calculateBottomPadding() + 96.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MiuixTheme.colorScheme.surface,
                            ),
                        ),
                    ),
            )
        }
    }
}
