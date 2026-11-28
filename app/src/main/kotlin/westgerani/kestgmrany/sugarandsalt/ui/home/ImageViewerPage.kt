package westgerani.kestgmrany.sugarandsalt.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import kotlin.math.min
import kotlin.math.roundToInt

val ImageViewerTransition: NavTransition = navGraphicsTransition(
    scrim = { 0f },
) { }

@Composable
fun ImageViewerPage() {
    val navigator = LocalNavigator.current
    val imageState = LocalHomeImageState.current
    val scope = LocalNavTransitionScope.current
    val bitmap = imageState.bitmap?.asImageBitmap()
    var pageBounds by remember { mutableStateOf(Rect.Zero) }

    DisposableEffect(Unit) {
        imageState.viewerOpen = true
        onDispose { imageState.viewerOpen = false }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { pageBounds = it.boundsInWindow() },
    ) {
        val density = LocalDensity.current
        val pageWidth = with(density) { maxWidth.toPx() }
        val pageHeight = with(density) { maxHeight.toPx() }
        val ratio = imageState.bitmap?.let { image -> image.height.toFloat() / image.width.toFloat() } ?: 1f
        val imageWidth = if (ratio > 0f) min(pageWidth, pageHeight / ratio) else pageWidth
        val imageHeight = if (ratio > 0f) imageWidth * ratio else pageHeight
        val targetLeft = (pageWidth - imageWidth) / 2f
        val targetTop = (pageHeight - imageHeight) / 2f
        val targetCenterX = targetLeft + imageWidth / 2f
        val targetCenterY = targetTop + imageHeight / 2f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { navigator.pop() }
                .graphicsLayer { alpha = (1f + scope.relativeDepth).coerceIn(0f, 1f) }
                .background(MiuixTheme.colorScheme.background),
        )
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset { IntOffset(targetLeft.roundToInt(), targetTop.roundToInt()) }
                    .size(
                        width = with(density) { imageWidth.toDp() },
                        height = with(density) { imageHeight.toDp() },
                    )
                    .graphicsLayer {
                        val progress = (1f + scope.relativeDepth).coerceIn(0f, 1f)
                        val start = imageState.cardBounds
                        val hasStart = start.width > 0f && start.height > 0f
                        val startWidth = if (hasStart) start.width else imageWidth
                        val startCenterX = if (hasStart) start.center.x - pageBounds.left else targetCenterX
                        val startCenterY = if (hasStart) start.center.y - pageBounds.top else targetCenterY
                        val startScale = startWidth / imageWidth
                        val currentScale = startScale + (1f - startScale) * progress
                        scaleX = currentScale
                        scaleY = currentScale
                        translationX = (startCenterX - targetCenterX) * (1f - progress)
                        translationY = (startCenterY - targetCenterY) * (1f - progress)
                        clip = true
                        shape = RoundedCornerShape(CardCornerRadius * (1f - progress))
                    },
            )
        }
    }
}
