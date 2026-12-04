@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.pie.PieChart
import com.patrykandpatrick.vico.compose.pie.PieChartHost
import com.patrykandpatrick.vico.compose.pie.data.PieChartModelProducer
import com.patrykandpatrick.vico.compose.pie.data.pieModel
import com.patrykandpatrick.vico.compose.pie.rememberPieChart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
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
import westgerani.kestgmrany.sugarandsalt.ui.model.toReadableSize
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import java.io.File
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun StorageUsagePage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }
    var sizes by remember { mutableStateOf<Map<StorageBucket, Long>>(emptyMap()) }
    val modelProducer = remember { PieChartModelProducer() }

    LaunchedEffect(Unit) {
        sizes = withContext(Dispatchers.IO) { readStorageSizes(context) }
    }

    LaunchedEffect(sizes) {
        val ordered = StorageBucket.values().map { bucket -> sizes[bucket] ?: 0L }
        if (ordered.any { bytes -> bytes > 0L }) {
            modelProducer.runTransaction {
                pieModel {
                    series(ordered)
                }
            }
        }
    }

    val darkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val orderedBytes = StorageBucket.values().map { bucket -> sizes[bucket] ?: 0L }
    val total = orderedBytes.sum()
    val sweeps = remember(orderedBytes) { sliceSweeps(orderedBytes) }
    val sliceProvider = remember(darkSurface) {
        PieChart.SliceProvider.series(
            StorageBucket.values().map { bucket ->
                PieChart.Slice(fill = Fill(bucketColor(bucket, darkSurface)))
            },
        )
    }
    val chart = rememberPieChart(
        sliceProvider = sliceProvider,
        spacing = SliceSpacing,
    )
    val chartCenter = with(LocalDensity.current) {
        val sizePx = ChartSize.toPx()
        Offset(sizePx / 2f, sizePx / 2f)
    }
    val chartRadius = with(LocalDensity.current) { ChartSize.toPx() / 2f }
    var pieCenter by remember { mutableStateOf(Offset.Zero) }
    var pieRadius by remember { mutableFloatStateOf(0f) }
    var pressedSlice by remember { mutableIntStateOf(-1) }
    var chartOrigin by remember { mutableStateOf(Offset.Zero) }
    val dotCenters = remember { mutableStateMapOf<Int, Offset>() }
    val lineProgress = remember { Animatable(0f) }

    LaunchedEffect(pressedSlice) {
        if (pressedSlice < 0) {
            lineProgress.animateTo(0f, tween(durationMillis = 90))
        } else {
            lineProgress.animateTo(1f, tween(durationMillis = 140))
        }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = stringResource(R.string.settings_storage),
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
                item {
                    SmallTitle(
                        stringResource(R.string.storage_breakdown),
                    )
                }
                item {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(ChartSpacing))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ChartSidePadding)
                                    .onGloballyPositioned { coordinates ->
                                        chartOrigin = coordinates.positionInRoot()
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.heightIn(min = ChartSize),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(ChartSize)
                                            .pointerInput(sweeps) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(
                                                        requireUnconsumed = false,
                                                    )
                                                    val longPress =
                                                        awaitLongPressOrCancellation(down.id)
                                                            ?: return@awaitEachGesture
                                                    pressedSlice = sliceIndexAt(
                                                        longPress.position,
                                                        chartCenter,
                                                        chartRadius,
                                                        sweeps,
                                                    )
                                                    waitForUpOrCancellation()
                                                    pressedSlice = -1
                                                }
                                            }
                                            .onGloballyPositioned { coordinates ->
                                                pieCenter =
                                                    coordinates.positionInRoot() -
                                                        chartOrigin +
                                                        Offset(
                                                            coordinates.size.width / 2f,
                                                            coordinates.size.height / 2f,
                                                        )
                                                pieRadius = min(
                                                    coordinates.size.width,
                                                    coordinates.size.height,
                                                ) / 2f
                                            },
                                    ) {
                                        if (total > 0L) {
                                            PieChartHost(
                                                chart = chart,
                                                modelProducer = modelProducer,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(ChartSpacing))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        StorageBucket.values().forEachIndexed { index, bucket ->
                                            val bytes = sizes[bucket] ?: 0L
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(LegendRowHeight),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(LegendDotSize)
                                                        .onGloballyPositioned { coordinates ->
                                                            dotCenters[index] =
                                                                coordinates.positionInRoot() -
                                                                    chartOrigin +
                                                                    Offset(
                                                                        coordinates.size.width / 2f,
                                                                        coordinates.size.height / 2f,
                                                                    )
                                                        }
                                                        .background(
                                                            bucketColor(bucket, darkSurface),
                                                            CircleShape,
                                                        ),
                                                )
                                                Spacer(modifier = Modifier.width(LegendDotGap))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = stringResource(bucket.labelRes),
                                                        style = MiuixTheme.textStyles.body2,
                                                        color = MiuixTheme.colorScheme
                                                            .onSurfaceVariantSummary,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        text = bytes.toReadableSize(),
                                                        style = MiuixTheme.textStyles.body1,
                                                        color = MiuixTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val index = pressedSlice
                                    val dot = dotCenters[index] ?: return@Canvas
                                    val sweep = sweeps.getOrNull(index) ?: return@Canvas
                                    val progress = lineProgress.value
                                    if (progress <= 0f) return@Canvas
                                    val angle = SliceStartAngle +
                                        sweeps.take(index).sum() + sweep / 2f
                                    val radians = angle * DegreesPerRadian
                                    if (pieRadius <= 0f) return@Canvas
                                    val edge = Offset(
                                        pieCenter.x + cos(radians) * pieRadius,
                                        pieCenter.y + sin(radians) * pieRadius,
                                    )
                                    val elbow = Offset(
                                        (dot.x - LegendElbowGap.toPx()).coerceAtLeast(
                                            edge.x + 8.dp.toPx(),
                                        ),
                                        dot.y,
                                    )
                                    val diagonal = (progress / 0.7f).coerceIn(0f, 1f)
                                    val horizontal =
                                        ((progress - 0.7f) / 0.3f).coerceIn(0f, 1f)
                                    val color = bucketColor(
                                        StorageBucket.values()[index],
                                        darkSurface,
                                    )
                                    drawLine(
                                        color = color,
                                        start = edge,
                                        end = lerp(edge, elbow, diagonal),
                                        strokeWidth = LeaderLineWidth.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                    if (diagonal >= 1f) {
                                        drawLine(
                                            color = color,
                                            start = elbow,
                                            end = lerp(elbow, dot, horizontal),
                                            strokeWidth = LeaderLineWidth.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(ChartSpacing))
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.storage_total),
                                    modifier = Modifier.weight(1f),
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                Text(
                                    text = total.toReadableSize(),
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(lazyListState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                trackPadding = contentPadding,
            )
        }
    }
}

private enum class StorageBucket(@StringRes val labelRes: Int) {
    Models(R.string.storage_models),
    Cache(R.string.storage_cache),
    Other(R.string.storage_other),
    App(R.string.storage_app),
}

private fun bucketColor(bucket: StorageBucket, darkSurface: Boolean): Color = when (bucket) {
    StorageBucket.Models -> ModelsColumnColor
    StorageBucket.Cache -> CacheColumnColor
    StorageBucket.Other -> if (darkSurface) OtherColumnColorDark else OtherColumnColor
    StorageBucket.App -> AppColumnColor
}

private fun sliceSweeps(weights: List<Long>): List<Float> {
    val totalWeight = weights.sumOf { it.coerceAtLeast(0L) }
    if (totalWeight <= 0L) return emptyList()
    return weights.map { weight -> weight.coerceAtLeast(0L) * 360f / totalWeight }
}

private fun sliceIndexAt(
    position: Offset,
    center: Offset,
    radius: Float,
    sweeps: List<Float>,
): Int {
    if (sweeps.isEmpty() || radius <= 0f) return -1
    val dx = position.x - center.x
    val dy = position.y - center.y
    if (hypot(dx, dy) > radius) return -1
    val degrees = (atan2(dy, dx) * DegreesPerRadian + 450f) % 360f
    var start = 0f
    sweeps.forEachIndexed { index, sweep ->
        if (degrees >= start && degrees < start + sweep) return index
        start += sweep
    }
    return -1
}

private fun readStorageSizes(context: Context): Map<StorageBucket, Long> {
    val modelsBytes = File(context.filesDir, ModelsDirName).totalBytes()
    val otherBytes = (context.filesDir.totalBytes() - modelsBytes).coerceAtLeast(0L)
    return mapOf(
        StorageBucket.Models to modelsBytes,
        StorageBucket.Cache to context.cacheDir.totalBytes(),
        StorageBucket.Other to otherBytes,
        StorageBucket.App to File(context.applicationInfo.sourceDir).length(),
    )
}

private fun File.totalBytes(): Long {
    if (!exists()) return 0L
    if (isFile) return length()
    val children = listFiles() ?: return 0L
    return children.sumOf { it.totalBytes() }
}

private const val ModelsDirName = "models"
private const val SliceStartAngle = -90f
private val DegreesPerRadian = PI.toFloat() / 180f
private val ChartSize = 148.dp
private val ChartSidePadding = 12.dp
private val ChartSpacing = 12.dp
private val LegendRowHeight = 48.dp
private val LegendDotSize = 8.dp
private val LegendDotGap = 6.dp
private val LegendElbowGap = 18.dp
private val LeaderLineWidth = 1.5.dp
private val SliceSpacing = 2.dp
private val ModelsColumnColor = Color(0xFF3193FB)
private val CacheColumnColor = Color(0xFFFF963A)
private val OtherColumnColor = Color(0xFF9DA2BC)
private val OtherColumnColorDark = Color(0xFF666F8E)
private val AppColumnColor = Color(0xFF38E191)
