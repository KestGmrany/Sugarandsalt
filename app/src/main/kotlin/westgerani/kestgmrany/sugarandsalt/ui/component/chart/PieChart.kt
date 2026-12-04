package westgerani.kestgmrany.sugarandsalt.ui.component.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

data class PieChartItem(
    val id: String,
    val label: String,
    val valueText: String,
    val weight: Long,
    val color: Color,
)

@Composable
fun PieChart(
    items: List<PieChartItem>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var selectedIndex by remember(items) { mutableIntStateOf(-1) }
    var chartSize by remember { mutableStateOf(IntSize.Zero) }
    val sweepProgress = remember { Animatable(0f) }
    val sweeps = remember(items) { sliceSweeps(items) }
    val insetPx = with(density) { PieInset.toPx() }
    val legendGapPx = with(density) { LegendGap.toPx() }
    val expandedPx = with(density) { ExpandedRadius.toPx() }
    val diameter = min(
        chartSize.height.toFloat(),
        chartSize.width * PieDiameterWidthRatio,
    ).coerceAtLeast(0f)
    val radius = diameter / 2f
    val center = Offset(radius + insetPx, chartSize.height / 2f)
    val legendLeftPx = center.x + radius + legendGapPx
    val legendWidthPx = (chartSize.width - legendLeftPx - insetPx).coerceAtLeast(0f)
    val legendWidth = with(density) { legendWidthPx.toDp() }
    val itemAlphas = items.mapIndexed { index, item ->
        key(item.id) {
            animateFloatAsState(
                targetValue = if (selectedIndex < 0 || selectedIndex == index) 1f else 0.35f,
                animationSpec = tween(durationMillis = 140),
                label = "pieChartFocusAlpha",
            ).value
        }
    }

    LaunchedEffect(items) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(1f, tween(durationMillis = 420))
    }

    Box(
        modifier = modifier.onSizeChanged { chartSize = it },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(items, sweeps, center, radius) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startIndex = sliceIndexAt(down.position, center, radius, sweeps)
                        if (startIndex == null) return@awaitEachGesture

                        selectedIndex = startIndex
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                if (!change.pressed) break
                                sliceIndexAt(change.position, center, radius, sweeps)
                                    ?.let { selectedIndex = it }
                                change.consume()
                            }
                        } finally {
                            selectedIndex = -1
                        }
                    }
                },
        ) {
            if (sweeps.isEmpty() || radius <= 0f) return@Canvas
            val progress = sweepProgress.value
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            var startAngle = StartAngle

            items.forEachIndexed { index, item ->
                val sweep = sweeps[index]
                val gap = if (sweep > SliceGapDegrees * 2f) SliceGapDegrees else 0f
                drawArc(
                    color = item.color.copy(alpha = itemAlphas[index]),
                    startAngle = startAngle + gap / 2f,
                    sweepAngle = ((sweep - gap) * progress).coerceAtLeast(0f),
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
                startAngle += sweep
            }

            val selectedSweep = sweeps.getOrNull(selectedIndex)
            if (selectedSweep != null) {
                val selectedStart = StartAngle + sweeps.take(selectedIndex).sum()
                val gap = if (selectedSweep > SliceGapDegrees * 2f) SliceGapDegrees else 0f
                drawArc(
                    color = items[selectedIndex].color,
                    startAngle = selectedStart + gap / 2f,
                    sweepAngle = ((selectedSweep - gap) * progress).coerceAtLeast(0f),
                    useCenter = true,
                    topLeft = Offset(
                        center.x - radius - expandedPx,
                        center.y - radius - expandedPx,
                    ),
                    size = Size((radius + expandedPx) * 2f, (radius + expandedPx) * 2f),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(legendLeftPx.roundToInt(), 0) }
                .width(legendWidth),
        ) {
            items.forEachIndexed { index, item ->
                val itemDescription = "${item.label}, ${item.valueText}"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(itemAlphas[index])
                        .semantics(mergeDescendants = true) {
                            contentDescription = itemDescription
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(item.color, CircleShape),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.label,
                            modifier = Modifier.weight(1f),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = item.valueText,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun sliceSweeps(items: List<PieChartItem>): List<Float> {
    if (items.isEmpty()) return emptyList()
    val totalWeight = items.sumOf { it.weight.coerceAtLeast(0L) }
    val hasWeight = totalWeight > 0L
    val unit = if (hasWeight) totalWeight.toFloat() else items.size.toFloat()
    return items.map { item ->
        val weight = if (hasWeight) item.weight.coerceAtLeast(0L).toFloat() else 1f
        weight / unit * FullTurn
    }
}

private fun sliceIndexAt(
    position: Offset,
    center: Offset,
    radius: Float,
    sweeps: List<Float>,
): Int? {
    if (radius <= 0f || sweeps.isEmpty()) return null
    val dx = position.x - center.x
    val dy = position.y - center.y
    if (hypot(dx, dy) > radius * SliceHitRadiusRatio) return null
    val degrees = (atan2(dy, dx) * DegreesPerRadian + DegreesOffset) % FullTurn
    var start = 0f
    sweeps.forEachIndexed { index, sweep ->
        if (degrees >= start && degrees < start + sweep) return index
        start += sweep
    }
    return null
}

private val PieInset = 4.dp
private val LegendGap = 12.dp
private val ExpandedRadius = 4.dp
private const val PieDiameterWidthRatio = 0.55f
private const val SliceHitRadiusRatio = 1.18f
private const val SliceGapDegrees = 1.2f
private const val StartAngle = -90f
private const val FullTurn = 360f
private const val DegreesOffset = 450f
private val DegreesPerRadian = 180f / PI.toFloat()
