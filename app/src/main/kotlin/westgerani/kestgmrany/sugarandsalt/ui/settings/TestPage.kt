@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop

@Composable
fun TestPage(
    padding: PaddingValues,
) {
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val cardImages = remember {
        List(demoCards.size) {
            if (Random.nextBoolean()) R.drawable.demo_card_1 else R.drawable.demo_card_2
        }
    }
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = stringResource(R.string.settings_test),
                    showTopAppBar = true,
                    isWideScreen = isWideScreen,
                    scrollBehavior = scrollBehavior,
                    isContentScrolled = contentUnderTopBar,
                    color = barColor,
                    navigationIcon = {
                        BackNavigationIcon(
                            onClick = { navigator.pop() },
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        val contentPadding = pageContentPadding(innerPadding, padding)
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                state = lazyListState,
                overscrollEffect = null,
                contentPadding = contentPadding,
                modifier = Modifier.pageScrollModifiers(
                    true,
                    true,
                    scrollBehavior,
                ),
            ) {
                item { Spacer(modifier = Modifier.height(12.dp)) }
                item {
                    Text(
                        text = "金米奖 · 卡片堆叠",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 30.dp, vertical = 10.dp),
                    )
                }
                item {
                    LayeredCardStack(
                        count = demoCards.size,
                        autoPlay = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                    ) { index ->
                        DemoCardContent(demoCards[index], cardImages[index])
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(lazyListState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                trackPadding = contentPadding,
            )
        }
    }
}

@Composable
fun LayeredCardStack(
    count: Int,
    modifier: Modifier = Modifier,
    layerCount: Int = 3,
    minScale: Float = 0.625f,
    peekStep: Dp = 9.dp,
    cardHorizontalInset: Dp = 44.dp,
    autoPlay: Boolean = false,
    autoPlayIntervalMillis: Long = 6000L,
    autoPlayDurationMillis: Int = 500,
    snapDurationMillis: Int = 300,
    content: @Composable (index: Int) -> Unit,
) {
    var cardPosition by remember { mutableFloatStateOf(0f) }
    var anchorIndex by remember { mutableIntStateOf(0) }
    var dragStartPosition by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var pressActive by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    var autoPlayJob by remember { mutableStateOf<Job?>(null) }
    var interactionTick by remember { mutableIntStateOf(0) }
    val velocityTracker = remember { VelocityTracker() }
    val layers = layerCount.coerceAtLeast(1)

    if (count > 0) {
        BoxWithConstraints(modifier = modifier) {
            val density = LocalDensity.current
            val cardWidth = maxWidth - cardHorizontalInset
            val cardHeight = cardWidth * 0.7488f
            val cardWidthPx = with(density) { cardWidth.toPx() }
            val peekPx = with(density) { peekStep.toPx() }
            val shift = (cardPosition - anchorIndex).coerceIn(-1f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .clipToBounds()
                    .pointerInput(cardWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragging = true
                                moving = true
                                settleJob?.cancel()
                                autoPlayJob?.cancel()
                                dragStartPosition = cardPosition
                                velocityTracker.resetTracking()
                            },
                            onDragEnd = {
                                dragging = false
                                interactionTick++
                                val velocityIndex =
                                    velocityTracker.calculateVelocity().x / cardWidthPx
                                val delta = cardPosition - dragStartPosition
                                val threshold = if (abs(velocityIndex) >= FlingIndexPerSecond) {
                                    FlingFraction
                                } else {
                                    CommitFraction
                                }
                                val target = when {
                                    delta <= -threshold -> floor(cardPosition)
                                    delta >= threshold -> ceil(cardPosition)
                                    else -> cardPosition.roundToInt().toFloat()
                                }
                                settleJob = scope.launch {
                                    try {
                                        animate(
                                            initialValue = cardPosition,
                                            targetValue = target,
                                            animationSpec = tween(
                                                snapDurationMillis,
                                                easing = LinearOutSlowInEasing,
                                            ),
                                        ) { value, _ -> cardPosition = value }
                                    } finally {
                                        anchorIndex = cardPosition.roundToInt()
                                        moving = false
                                    }
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                interactionTick++
                                settleJob = scope.launch {
                                    try {
                                        animate(
                                            initialValue = cardPosition,
                                            targetValue = cardPosition.roundToInt().toFloat(),
                                            animationSpec = tween(
                                                snapDurationMillis,
                                                easing = LinearOutSlowInEasing,
                                            ),
                                        ) { value, _ -> cardPosition = value }
                                    } finally {
                                        anchorIndex = cardPosition.roundToInt()
                                        moving = false
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                cardPosition -= dragAmount / cardWidthPx
                            },
                        )
                    },
            ) {
                val backward = shift < 0f
                val travel = abs(shift)
                val slots = if (backward) {
                    listOf(
                        CardSlot(anchorIndex - 3, 3f - travel, travel),
                        CardSlot(anchorIndex - 2, 2f - travel, 1f),
                        CardSlot(anchorIndex, 0f, 1f),
                        CardSlot(anchorIndex - 1, travel - 1f, travel),
                    )
                } else {
                    listOf(
                        CardSlot(
                            anchorIndex - 2,
                            2f + travel,
                            (layers - (2f + travel)).coerceIn(0f, 1f),
                        ),
                        CardSlot(
                            anchorIndex - 1,
                            1f + travel,
                            (layers - (1f + travel)).coerceIn(0f, 1f),
                        ),
                        CardSlot(anchorIndex, travel, 1f),
                        CardSlot(anchorIndex + 1, travel - 1f, 1f),
                    )
                }.map { slot -> slot.copy(index = (slot.index % count + count) % count) }

                slots.forEach { slot ->
                    val index = slot.index
                    val placed = slot.placed
                    val cardAlpha = slot.alpha.coerceIn(0f, 1f)
                    val scale = (1f - max(placed, 0f) * (1f - minScale) / layers)
                        .coerceIn(minScale, 1f)
                    val translation = if (placed < 0f) {
                        placed * cardWidthPx
                    } else {
                        placed * peekPx + (1f - scale) * cardWidthPx / 2f
                    }
                    val canPress = !moving && shift == 0f && index == anchorIndex
                    key(index) {
                        var pressed by remember { mutableStateOf(false) }
                        val pressedScale by animateFloatAsState(
                            targetValue = if (pressed) PressedScale else 1f,
                            animationSpec = tween(durationMillis = 200),
                            label = "cardPressScale",
                        )
                        val dragged = if (dragging) {
                            (abs(cardPosition - dragStartPosition) / PressRestoreFraction)
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val pressScale = pressedScale + (1f - pressedScale) * dragged
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .height(cardHeight)
                                .zIndex(-placed)
                                .graphicsLayer {
                                    scaleX = scale * pressScale
                                    scaleY = scale * pressScale
                                    translationX = translation
                                    alpha = cardAlpha
                                    transformOrigin = TransformOrigin.Center
                                }
                                .pointerInput(canPress) {
                                    if (canPress) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            pressed = true
                                            pressActive = true
                                            try {
                                                waitForUpOrCancellation()
                                            } finally {
                                                pressed = false
                                                pressActive = false
                                                interactionTick++
                                            }
                                        }
                                    }
                                },
                        ) {
                            content(index)
                        }
                    }
                }
            }
        }
    }

    if (autoPlay && count > 0) {
        LaunchedEffect(count, autoPlayIntervalMillis, interactionTick) {
            while (true) {
                delay(autoPlayIntervalMillis)
                if (!dragging && !pressActive) {
                    settleJob?.cancel()
                    autoPlayJob?.cancel()
                    autoPlayJob = scope.launch {
                        moving = true
                        try {
                            animate(
                                initialValue = cardPosition,
                                targetValue = cardPosition.roundToInt() + 1f,
                                animationSpec = tween(
                                    autoPlayDurationMillis,
                                    easing = LinearOutSlowInEasing,
                                ),
                            ) { value, _ -> cardPosition = value }
                        } finally {
                            anchorIndex = cardPosition.roundToInt()
                            moving = false
                        }
                    }
                    autoPlayJob?.join()
                }
            }
        }
    }
}

private data class CardSlot(
    val index: Int,
    val placed: Float,
    val alpha: Float,
)

private val demoCards = (10 downTo 1).map { number -> "$number#" }

private const val CommitFraction = 0.34f
private const val FlingFraction = 0.08f
private const val FlingIndexPerSecond = 1.6f
private const val PressedScale = 0.97f
private const val PressRestoreFraction = 0.15f

@Composable
private fun DemoCardContent(number: String, imageRes: Int) {
    Card(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "示例示例",
                    style = MiuixTheme.textStyles.footnote1,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Text(
                    text = number,
                    style = MiuixTheme.textStyles.title2,
                    color = Color.White,
                )
                Text(
                    text = "示例示例",
                    style = MiuixTheme.textStyles.body2,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}
