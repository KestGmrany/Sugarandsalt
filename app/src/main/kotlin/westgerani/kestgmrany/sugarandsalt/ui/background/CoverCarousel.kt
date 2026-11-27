package westgerani.kestgmrany.sugarandsalt.ui.background

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.util.Size
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeomSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.squircle.SquircleDefaults
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

internal const val CARD_WIDTH_RATIO = 0.45f
internal const val CARD_RADIUS_RATIO = 0.136f
internal const val ADD_CIRCLE_RATIO = 0.27f
internal const val ADD_ICON_RATIO = 0.14f
internal const val DELETE_CIRCLE_RATIO = 0.16f
internal const val CARD_BADGE_CENTER_RATIO = 0.25f
internal const val DELETE_BAR_WIDTH_RATIO = 0.44f
internal val CARD_STROKE = Color.Black.copy(alpha = 0.1f)
internal val CARD_STROKE_WIDTH = 1.dp
internal const val BADGE_FADE_MS = 150
internal const val BADGE_FROM_SCALE = 0.75f
internal const val COVER_FADE_MS = 150
internal val BLOCK_GAP = 24.dp
internal const val BUTTON_FADE_MS = 200

private val GAP_VISUAL = 25.dp
private const val CARD_MIN_SCALE = 0.85f
private const val DELETE_CARD_MS = 200
private const val SETTLE_EPS = 0.02f
private val FLING_TRIGGER_VELOCITY = 125.dp
private const val MAX_SETTLE_VELOCITY = 8000f
private const val SETTLE_SNAP_PX = 1.5f
private const val SETTLE_OMEGA = 20f
private const val SETTLE_FIX_MS = 180

internal fun cardBadgeOverflow(cardW: Dp): Dp =
    cardW * DELETE_CIRCLE_RATIO * (0.5f - CARD_BADGE_CENTER_RATIO) + 1.dp

internal fun pagerVPadding(cardW: Dp): Dp = cardBadgeOverflow(cardW)

@Composable
internal fun rememberScreenSizePx(): Size {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val density = LocalDensity.current
    return remember(cfg.screenWidthDp, cfg.screenHeightDp, density) {
        runCatching {
            val b = ctx.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            Size(b.width(), b.height())
        }.getOrElse {
            with(density) {
                Size(cfg.screenWidthDp.dp.roundToPx(), cfg.screenHeightDp.dp.roundToPx())
            }
        }
    }
}

@Composable
internal fun rememberClickHaptic(): () -> Unit {
    val hapticFeedback = LocalHapticFeedback.current
    return remember(hapticFeedback) {
        { hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick) }
    }
}

internal data class CoverItem(
    val id: String,
    val cover: File?,
    val src: RectF? = null,
)

private fun decodeCard(file: File, src: RectF?): Bitmap? = runCatching {
    val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
    if (src == null) return@runCatching bmp
    val w = bmp.width
    val h = bmp.height
    val x = (src.left * w).toInt().coerceIn(0, w - 1)
    val y = (src.top * h).toInt().coerceIn(0, h - 1)
    val cw = (src.width() * w).toInt().coerceIn(1, w - x)
    val ch = (src.height() * h).toInt().coerceIn(1, h - y)
    runCatching { Bitmap.createBitmap(bmp, x, y, cw, ch) }.getOrDefault(bmp)
}.getOrNull()

@Composable
internal fun rememberCover(file: File?, src: RectF? = null): Bitmap? {
    val key = (file?.absolutePath ?: "") + "|" + (src?.toShortString() ?: "")
    val bmp by produceState<Bitmap?>(initialValue = null, key) {
        value = file?.let { withContext(Dispatchers.IO) { decodeCard(it, src) } }
    }
    return bmp
}

@Composable
internal fun NewCard(
    cardW: Dp,
    cardH: Dp,
    radius: Dp,
    modifier: Modifier,
    surface: Color = MiuixTheme.colorScheme.surfaceContainerHigh,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .size(cardW, cardH)
            .squircleClip(radius)
            .background(surface)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(cardW * ADD_CIRCLE_RATIO)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MiuixIcons.Add,
                contentDescription = "新建",
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(cardW * ADD_ICON_RATIO),
            )
        }
    }
}

@Composable
internal fun RemoveBadge(
    diameter: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .size(diameter)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.error)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(diameter)) {
            val w = size.width * DELETE_BAR_WIDTH_RATIO
            val h = 1.8.dp.toPx()
            drawRoundRect(
                color = Color.White,
                topLeft = Offset((size.width - w) / 2f, (size.height - h) / 2f),
                size = GeomSize(w, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )
        }
    }
}

internal fun Modifier.squircleStroke(
    width: () -> Dp,
    color: () -> Color,
    radius: Dp,
): Modifier = drawWithCache {
    val path = Path()
    onDrawWithContent {
        drawContent()
        val w = width().toPx()
        if (w <= 0f) return@onDrawWithContent
        val innerW = size.width - w
        val innerH = size.height - w
        if (innerW <= 0f || innerH <= 0f) return@onDrawWithContent
        path.rewind()
        path.addSquircleRect(
            width = innerW,
            height = innerH,
            cornerRadius = (radius.toPx() - w / 2f).coerceAtLeast(0f),
            extension = SquircleDefaults.Extension,
            squircleEnabled = true,
        )
        translate(w / 2f, w / 2f) {
            drawPath(path, color(), style = Stroke(width = w))
        }
    }
}

@Composable
internal fun CardImage(bitmap: Bitmap?, modifier: Modifier = Modifier) {
    if (bitmap != null) {
        var shown by remember(bitmap) { mutableStateOf(false) }
        LaunchedEffect(bitmap) { shown = true }
        val a by animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = tween(durationMillis = COVER_FADE_MS),
            label = "coverFade",
        )
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.graphicsLayer { alpha = a },
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
internal fun CoverCarousel(
    items: List<CoverItem>,
    initialPage: Int,
    activeId: String,
    deletingId: String?,
    shiftDir: Float,
    shiftFromPage: Int,
    shiftToken: Int,
    screen: Size,
    focusPage: Int = -1,
    focusToken: Int = 0,
    onFocus: (Int) -> Unit,
    onNew: () -> Unit,
    onClick: (CoverItem) -> Unit,
    onDelete: (CoverItem) -> Unit,
    onDeleteSettled: () -> Unit,
    allowDelete: Boolean = true,
) {
    val density = LocalDensity.current
    val haptic = rememberClickHaptic()

    val cardWPx = screen.width * CARD_WIDTH_RATIO
    val cardHPx = cardWPx * screen.height / screen.width
    val radiusPx = cardWPx * CARD_RADIUS_RATIO
    val cardW: Dp = with(density) { cardWPx.toDp() }
    val cardH: Dp = with(density) { cardHPx.toDp() }
    val radius: Dp = with(density) { radiusPx.toDp() }
    val gapPx = with(density) { GAP_VISUAL.toPx() } - cardWPx * (1f - CARD_MIN_SCALE) / 2f
    val gap: Dp = with(density) { gapPx.toDp() }
    val pagerPadding = pagerVPadding(cardW)
    val pageStep = cardWPx + gapPx

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)

    LaunchedEffect(focusToken) {
        if (focusToken == 0) return@LaunchedEffect
        if (focusPage < 0) return@LaunchedEffect
        listState.animateScrollToItem(focusPage.coerceIn(0, items.size))
    }

    val shift = remember(shiftToken) { Animatable(if (shiftToken == 0) 1f else 0f) }
    var shifting by remember(shiftToken) { mutableStateOf(shiftToken != 0) }
    LaunchedEffect(shiftToken) {
        if (shiftToken == 0) return@LaunchedEffect
        shift.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 1f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
        shifting = false
    }

    LaunchedEffect(deletingId) {
        if (deletingId == null) return@LaunchedEffect
        delay(DELETE_CARD_MS.toLong())
        onDeleteSettled()
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val viewportPx = constraints.maxWidth.toFloat()
        val sidePx: Float = ((viewportPx - cardWPx) / 2f).coerceAtLeast(0f)
        val side: Dp = with(density) { sidePx.toDp() }

        val centerPos = remember(pageStep) {
            derivedStateOf {
                val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                if (first == null) Float.NaN else first.index - first.offset / pageStep
            }
        }
        val pageCountState = rememberUpdatedState(items.size)
        val settledPage = remember(centerPos) {
            derivedStateOf {
                if (listState.isScrollInProgress) return@derivedStateOf -1
                val p = centerPos.value
                if (p.isNaN()) return@derivedStateOf -1
                val nearest = p.roundToInt()
                if (abs(p - nearest) < SETTLE_EPS) {
                    nearest.coerceIn(0, pageCountState.value)
                } else {
                    -1
                }
            }
        }
        val focusCb by rememberUpdatedState(onFocus)
        val nearestPage = remember(centerPos) {
            derivedStateOf {
                val p = centerPos.value
                if (p.isNaN()) -1 else p.roundToInt().coerceIn(0, pageCountState.value)
            }
        }
        LaunchedEffect(nearestPage) {
            snapshotFlow { nearestPage.value }
                .distinctUntilChanged()
                .collect { p -> if (p >= 0) focusCb(p) }
        }

        val fling = remember(pageStep, items.size) {
            SnapPageFlingBehavior(
                pageStep = pageStep,
                lastPage = items.size,
                centerOf = { centerPos.value },
                triggerVelocity = with(density) { FLING_TRIGGER_VELOCITY.toPx() },
            )
        }

        fun itemTransform(page: Int): Modifier = Modifier.graphicsLayer {
            val ext = if (
                shiftDir != 0f && (shiftDir < 0f || page >= shiftFromPage)
            ) {
                (1f - shift.value) * shiftDir
            } else {
                0f
            }
            val p = centerPos.value
            val d = if (p.isNaN()) 1f else (page - p + ext).coerceIn(-1f, 1f)
            val s = 1f - (1f - CARD_MIN_SCALE) * abs(d)
            scaleX = s
            scaleY = s
            if (ext != 0f) translationX = ext * pageStep
            transformOrigin = TransformOrigin(0.5f, 0.5f)
        }

        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(cardH + pagerPadding * 2),
            contentPadding = PaddingValues(horizontal = side, vertical = pagerPadding),
            horizontalArrangement = Arrangement.spacedBy(gap),
            flingBehavior = fling,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "new") {
                val newSettled by remember(centerPos, shiftToken) {
                    derivedStateOf { settledPage.value == 0 && !shifting }
                }
                NewCard(
                    cardW = cardW,
                    cardH = cardH,
                    radius = radius,
                    modifier = itemTransform(0),
                    enabled = newSettled,
                    onClick = { haptic(); onNew() },
                )
            }
            itemsIndexed(items, key = { _, it -> it.id }) { i, item ->
                val page = i + 1
                val settled by remember(page, shiftToken) {
                    derivedStateOf { settledPage.value == page && !shifting }
                }
                CoverCard(
                    item = item,
                    cardW = cardW,
                    cardH = cardH,
                    radius = radius,
                    clickable = settled,
                    showDelete = allowDelete && settled && item.id != activeId,
                    removing = item.id == deletingId,
                    modifier = itemTransform(page),
                    onClick = { haptic(); onFocus(page); onClick(item) },
                    onDelete = { onDelete(item) },
                )
            }
        }
    }
}

@Composable
private fun CoverCard(
    item: CoverItem,
    cardW: Dp,
    cardH: Dp,
    radius: Dp,
    clickable: Boolean,
    showDelete: Boolean,
    removing: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val cover = rememberCover(item.cover, item.src)
    val removeAnim by animateFloatAsState(
        targetValue = if (removing) 0f else 1f,
        animationSpec = tween(durationMillis = DELETE_CARD_MS),
    )
    val deleteAnim by animateFloatAsState(
        targetValue = if (showDelete) 1f else 0f,
        animationSpec = tween(durationMillis = BADGE_FADE_MS),
    )
    Box(
        modifier = modifier
            .size(cardW, cardH)
            .graphicsLayer {
                scaleX = removeAnim
                scaleY = removeAnim
                alpha = removeAnim
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .squircleClip(radius)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                .squircleStroke({ CARD_STROKE_WIDTH }, { CARD_STROKE }, radius)
                .clickable(enabled = clickable, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            CardImage(cover, Modifier.fillMaxSize())
        }
        if (deleteAnim > 0f) {
            val d = cardW * DELETE_CIRCLE_RATIO
            RemoveBadge(
                diameter = d,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(1f)
                    .offset(
                        x = d * CARD_BADGE_CENTER_RATIO,
                        y = -d * CARD_BADGE_CENTER_RATIO,
                    )
                    .graphicsLayer {
                        val s = BADGE_FROM_SCALE + (1f - BADGE_FROM_SCALE) * deleteAnim
                        scaleX = s
                        scaleY = s
                        alpha = deleteAnim
                    },
                onClick = onDelete,
            )
        }
    }
}

private class SnapPageFlingBehavior(
    private val pageStep: Float,
    private val lastPage: Int,
    private val centerOf: () -> Float,
    private val triggerVelocity: Float,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val start = centerOf()
        if (start.isNaN()) return 0f
        val dir = when {
            initialVelocity > triggerVelocity -> 1
            initialVelocity < -triggerVelocity -> -1
            else -> 0
        }
        val raw = when (dir) {
            1 -> floor(start).toInt() + 1
            -1 -> ceil(start).toInt() - 1
            else -> start.roundToInt()
        }
        val target = raw.coerceIn(0, lastPage.coerceAtLeast(0))
        val delta = (target - start) * pageStep
        if (abs(delta) < 0.5f) return 0f
        val vCap = minOf(MAX_SETTLE_VELOCITY, SETTLE_OMEGA * abs(delta) * 0.9f)
        val anim = Animatable(0f)
        var dragged = 0f
        anim.animateTo(
            targetValue = delta,
            initialVelocity = initialVelocity.coerceIn(-vCap, vCap),
            animationSpec = spring(
                dampingRatio = 1f,
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = SETTLE_SNAP_PX,
            ),
        ) {
            val step = value - dragged
            dragged = value
            scrollBy(step)
        }
        withFrameNanos { }
        val off = (target - centerOf()) * pageStep
        if (abs(off) > 0.5f && abs(off) < pageStep) {
            val fix = Animatable(0f)
            var done = 0f
            fix.animateTo(
                targetValue = off,
                animationSpec = tween(
                    durationMillis = SETTLE_FIX_MS,
                    easing = FastOutSlowInEasing,
                ),
            ) {
                scrollBy(value - done)
                done = value
            }
        }
        return 0f
    }
}
