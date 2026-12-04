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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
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
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

data class CylinderChartItem(
    val id: String,
    val label: String,
    val valueText: String,
    val weight: Long,
    val color: Color,
)

private data class CylinderSegment(
    val index: Int,
    val top: Float,
    val bottom: Float,
) {
    val centerY: Float
        get() = (top + bottom) / 2f
}

private data class CylinderGeometry(
    val left: Float,
    val right: Float,
    val width: Float,
    val segments: List<CylinderSegment>,
) {
    val top: Float
        get() = segments.firstOrNull()?.top ?: 0f

    val bottom: Float
        get() = segments.lastOrNull()?.bottom ?: 0f

    fun segmentIndexAt(y: Float): Int? = segments
        .firstOrNull { y in it.top..it.bottom }
        ?.index
}

private enum class GestureAxis {
    Undecided,
    Vertical,
    Horizontal,
}

@Composable
fun CylinderChart(
    items: List<CylinderChartItem>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var selectedIndex by remember(items) { mutableIntStateOf(-1) }
    var chartSize by remember { mutableStateOf(IntSize.Zero) }
    var chartOrigin by remember { mutableStateOf(Offset.Zero) }
    val legendCenters = remember(items) { mutableStateMapOf<Int, Offset>() }
    val lineProgress = remember { Animatable(0f) }
    val groupWidthPx = min(
        chartSize.width * ChartGroupWidthRatio,
        chartSize.height * ChartGroupHeightRatio,
    )
    val cylinderWidthPx = groupWidthPx * CylinderWidthShare
    val legendGapPx = groupWidthPx * LegendGapShare
    val legendWidthPx = groupWidthPx * LegendWidthShare
    val legendWidth = with(density) { legendWidthPx.toDp() }
    val groupLeftPx = ((chartSize.width - groupWidthPx) * ChartGroupLeftRatio)
        .coerceAtLeast(0f)
    val cylinderBodyHeight = (
        chartSize.height - cylinderWidthPx * EllipseHeightRatio
    ).coerceAtLeast(items.size.toFloat())
    val cylinderTop = ((chartSize.height - cylinderBodyHeight) / 2f).coerceAtLeast(0f)
    val legendTopPx = (
        cylinderTop - cylinderWidthPx * EllipseHeightRatio / 2f
    ).coerceAtLeast(0f)
    val geometry = remember(items, chartSize, density) {
        calculateCylinderGeometry(
            items = items,
            size = chartSize,
            cylinderLeft = groupLeftPx,
            cylinderWidth = cylinderWidthPx,
            top = cylinderTop,
            bottomInset = chartSize.height - cylinderTop - cylinderBodyHeight,
        )
    }
    val darkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val itemAlphas = items.mapIndexed { index, item ->
        key(item.id) {
            animateFloatAsState(
                targetValue = if (selectedIndex < 0 || selectedIndex == index) {
                    1f
                } else if (darkSurface) {
                    0.18f
                } else {
                    0.14f
                },
                animationSpec = tween(durationMillis = 140),
                label = "cylinderChartFocusAlpha",
            ).value
        }
    }

    LaunchedEffect(selectedIndex >= 0) {
        if (selectedIndex < 0) {
            lineProgress.animateTo(0f, tween(durationMillis = 100))
        } else {
            lineProgress.animateTo(1f, tween(durationMillis = 140))
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { chartSize = it }
            .onGloballyPositioned { chartOrigin = it.positionInRoot() },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(items, geometry) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val capRadius = geometry.width * 0.09f
                        val startedInCylinder =
                            down.position.x in geometry.left..geometry.right &&
                                down.position.y in
                                (geometry.top - capRadius)..(geometry.bottom + capRadius)
                        if (!startedInCylinder) return@awaitEachGesture

                        selectedIndex = geometry.segmentIndexAt(
                            down.position.y.coerceIn(geometry.top, geometry.bottom),
                        ) ?: -1
                        var accumulatedDrag = Offset.Zero
                        var gestureAxis = GestureAxis.Undecided
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                if (!change.pressed) break
                                accumulatedDrag += change.position - change.previousPosition
                                if (gestureAxis == GestureAxis.Undecided &&
                                    maxOf(
                                        abs(accumulatedDrag.x),
                                        abs(accumulatedDrag.y),
                                    ) > viewConfiguration.touchSlop
                                ) {
                                    gestureAxis = if (
                                        abs(accumulatedDrag.y) > abs(accumulatedDrag.x)
                                    ) {
                                        GestureAxis.Vertical
                                    } else {
                                        GestureAxis.Horizontal
                                    }
                                }
                                when (gestureAxis) {
                                    GestureAxis.Vertical -> {
                                        geometry.segmentIndexAt(
                                            change.position.y.coerceIn(
                                                geometry.top,
                                                geometry.bottom,
                                            ),
                                        )
                                            ?.let { selectedIndex = it }
                                        change.consume()
                                    }

                                    GestureAxis.Horizontal -> selectedIndex = -1
                                    GestureAxis.Undecided -> Unit
                                }
                            }
                        } finally {
                            selectedIndex = -1
                        }
                    }
                },
        ) {
            if (geometry.segments.isEmpty()) return@Canvas
            val ellipseHeight = geometry.width * EllipseHeightRatio
            val leftLighten = if (darkSurface) 0.03f else 0.04f
            val rightDarken = if (darkSurface) 0.06f else 0.05f
            val capDarken = if (darkSurface) 0.08f else 0.06f

            geometry.segments.asReversed().forEach { segment ->
                val item = items[segment.index]
                val alpha = itemAlphas[segment.index]
                val bodyTop = segment.top
                val curveDepth = ellipseHeight / 2f
                val centerX = (geometry.left + geometry.right) / 2f
                val radiusX = geometry.width / 2f
                val bodyPath = Path().apply {
                    moveTo(geometry.left, bodyTop)
                    lineTo(geometry.left, segment.bottom)
                    cubicTo(
                        geometry.left,
                        segment.bottom + EllipseControlPoint * curveDepth,
                        centerX - EllipseControlPoint * radiusX,
                        segment.bottom + curveDepth,
                        centerX,
                        segment.bottom + curveDepth,
                    )
                    cubicTo(
                        centerX + EllipseControlPoint * radiusX,
                        segment.bottom + curveDepth,
                        geometry.right,
                        segment.bottom + EllipseControlPoint * curveDepth,
                        geometry.right,
                        segment.bottom,
                    )
                    lineTo(geometry.right, bodyTop)
                    cubicTo(
                        geometry.right,
                        bodyTop + EllipseControlPoint * curveDepth,
                        centerX + EllipseControlPoint * radiusX,
                        bodyTop + curveDepth,
                        centerX,
                        bodyTop + curveDepth,
                    )
                    cubicTo(
                        centerX - EllipseControlPoint * radiusX,
                        bodyTop + curveDepth,
                        geometry.left,
                        bodyTop + EllipseControlPoint * curveDepth,
                        geometry.left,
                        bodyTop,
                    )
                    close()
                }
                drawPath(
                    path = bodyPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            lerp(item.color, Color.White, leftLighten).copy(alpha = alpha),
                            lerp(item.color, Color.White, leftLighten * 0.55f)
                                .copy(alpha = alpha),
                            item.color.copy(alpha = alpha),
                            lerp(item.color, Color.Black, rightDarken * 0.45f)
                                .copy(alpha = alpha),
                            lerp(item.color, Color.Black, rightDarken)
                                .copy(alpha = alpha),
                        ),
                        startX = geometry.left,
                        endX = geometry.right,
                    ),
                )
                if (segment.index == 0) {
                    drawOval(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                lerp(item.color, Color.Black, capDarken * 0.55f)
                                    .copy(alpha = alpha),
                                lerp(item.color, Color.Black, capDarken * 0.72f)
                                    .copy(alpha = alpha),
                                lerp(item.color, Color.Black, capDarken)
                                    .copy(alpha = alpha),
                            ),
                            startX = geometry.left,
                            endX = geometry.right,
                        ),
                        topLeft = Offset(geometry.left, segment.top - ellipseHeight / 2f),
                        size = Size(geometry.width, ellipseHeight),
                    )
                }
            }

            val selectedSegment = geometry.segments.getOrNull(selectedIndex)
            val legendCenter = legendCenters[selectedIndex]
            if (selectedSegment != null && legendCenter != null && lineProgress.value > 0f) {
                val start = Offset(geometry.right, selectedSegment.centerY)
                val end = legendCenter
                val elbow = Offset(
                    x = (end.x - 26.dp.toPx()).coerceAtLeast(start.x + 10.dp.toPx()),
                    y = end.y,
                )
                val diagonalProgress = (lineProgress.value / 0.72f).coerceIn(0f, 1f)
                val horizontalProgress =
                    ((lineProgress.value - 0.72f) / 0.28f).coerceIn(0f, 1f)
                val diagonalEnd = lerp(start, elbow, diagonalProgress)
                drawLine(
                    color = items[selectedIndex].color,
                    start = start,
                    end = diagonalEnd,
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                if (diagonalProgress >= 1f) {
                    drawLine(
                        color = items[selectedIndex].color,
                        start = elbow,
                        end = lerp(elbow, end, horizontalProgress),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset {
                    IntOffset(
                        x = (groupLeftPx + cylinderWidthPx + legendGapPx).roundToInt(),
                        y = legendTopPx.roundToInt(),
                    )
                }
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
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .onGloballyPositioned { coordinates ->
                                    val position = coordinates.positionInRoot() - chartOrigin
                                    legendCenters[index] = position + Offset(
                                        coordinates.size.width / 2f,
                                        coordinates.size.height / 2f,
                                    )
                                }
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

private fun calculateCylinderGeometry(
    items: List<CylinderChartItem>,
    size: IntSize,
    cylinderLeft: Float,
    cylinderWidth: Float,
    top: Float,
    bottomInset: Float,
): CylinderGeometry {
    if (items.isEmpty() || size.width <= 0 || size.height <= 0) {
        return CylinderGeometry(0f, 0f, 0f, emptyList())
    }
    val width = min(cylinderWidth, size.width.toFloat()).coerceAtLeast(1f)
    val left = cylinderLeft.coerceIn(
        minimumValue = 0f,
        maximumValue = (size.width - width).coerceAtLeast(0f),
    )
    val bottom = (size.height - bottomInset).coerceAtLeast(top + items.size)
    val availableHeight = (bottom - top).coerceAtLeast(items.size.toFloat())
    val minimumSegmentHeight = min(
        width * MinSegmentHeightToWidthRatio,
        availableHeight / items.size,
    )
    val proportionalHeight = (
        availableHeight - minimumSegmentHeight * items.size
    ).coerceAtLeast(0f)
    val summedWeight = items.sumOf { it.weight.coerceAtLeast(0L) }
    val hasWeight = summedWeight > 0L
    val totalWeight = summedWeight
        .takeIf { hasWeight }
        ?: items.size.toLong()
    var currentTop = top
    val segments = items.mapIndexed { index, item ->
        val weight = if (hasWeight) {
            item.weight.coerceAtLeast(0L)
        } else {
            1L
        }
        val height = if (index == items.lastIndex) {
            bottom - currentTop
        } else {
            minimumSegmentHeight +
                proportionalHeight * (weight.toFloat() / totalWeight.toFloat())
        }
        CylinderSegment(
            index = index,
            top = currentTop,
            bottom = (currentTop + height).coerceAtMost(bottom),
        ).also { currentTop = it.bottom }
    }
    return CylinderGeometry(
        left = left,
        right = left + width,
        width = width,
        segments = segments,
    )
}

private const val EllipseControlPoint = 0.5522848f
private const val EllipseHeightRatio = 0.19f
private const val ChartGroupWidthRatio = 0.78f
private const val ChartGroupHeightRatio = 0.8f
private const val ChartGroupLeftRatio = 0.12f
private const val CylinderWidthShare = 0.39726028f
private const val LegendGapShare = 0.12328767f
private const val LegendWidthShare = 0.47945205f
private const val MinSegmentHeightToWidthRatio = 0.05f
