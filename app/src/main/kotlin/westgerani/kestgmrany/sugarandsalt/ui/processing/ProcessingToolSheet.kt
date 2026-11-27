package westgerani.kestgmrany.sugarandsalt.ui.processing

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.ZoomIn
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ProcessingTool(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

object ProcessingTools {

    val items: List<ProcessingTool> = listOf(
        ProcessingTool("crop", "裁剪", Icons.Rounded.Crop),
        ProcessingTool("filter", "滤镜", Icons.Rounded.PhotoFilter),
        ProcessingTool("zoom", "放大", Icons.Rounded.ZoomIn),
        ProcessingTool("picker", "取色", Icons.Rounded.Colorize),
        ProcessingTool("upscale", "超分", Icons.Rounded.AutoAwesome),
        ProcessingTool("downscale", "降分", Icons.Rounded.BlurOn),
        ProcessingTool("denoise", "降噪", Icons.Rounded.Grain),
        ProcessingTool("matting", "抠图", Icons.Rounded.AutoFixHigh),
        ProcessingTool("convert", "格式转换", Icons.Rounded.DonutLarge),
        ProcessingTool("vectorize", "矢量化", filter_retrolux),
        ProcessingTool("compress", "压缩", Icons.Rounded.Compress),
        ProcessingTool("watermark", "水印", Icons.AutoMirrored.Rounded.BrandingWatermark),
        ProcessingTool("compare", "对比", Icons.Rounded.Compare),
        ProcessingTool("wallpaper", "壁纸", Icons.Rounded.Wallpaper),
        ProcessingTool("ocr", "OCR", Icons.Rounded.DocumentScanner),
        ProcessingTool("frame", "带壳", mobile),
        ProcessingTool("sample1", "示例", Icons.Rounded.AutoAwesome),
        ProcessingTool("sample2", "示例", Icons.Rounded.AutoAwesome),
        ProcessingTool("sample3", "示例", Icons.Rounded.AutoAwesome),
        ProcessingTool("sample4", "示例", Icons.Rounded.AutoAwesome),
        ProcessingTool("sample5", "示例", Icons.Rounded.AutoAwesome),
        ProcessingTool("sample6", "示例", Icons.Rounded.AutoAwesome),
        ProcessingTool("sample7", "示例", Icons.Rounded.AutoAwesome),
        ProcessingTool("sample8", "示例", Icons.Rounded.AutoAwesome),
    )

    fun label(id: String): String = items.firstOrNull { it.id == id }?.label ?: id
}

@Composable
fun ProcessingToolSheet(
    tools: List<ProcessingTool>,
    onToolClick: (ProcessingTool) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
    peekHeight: Dp = 120.dp,
    expandedFraction: Float = 1f,
    bottomInset: Dp = 0.dp,
    topInset: Dp = 0.dp,
    onExpandProgress: (Float) -> Unit = {},
) {
    val density = LocalDensity.current
    val shape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val blurActive = backdrop != null
    val sheetColor = MiuixTheme.colorScheme.surface
    val darkTheme = sheetColor.luminance() < 0.5f

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val available = if (maxHeight.value.isFinite()) maxHeight else peekHeight * 2
        val effectivePeek = peekHeight + bottomInset
        val expandedHeight = (available * expandedFraction - topInset).coerceAtLeast(effectivePeek)
        val peekPx = with(density) { effectivePeek.toPx() }
        val expandedPx = with(density) { expandedHeight.toPx() }
        val travelPx = expandedPx - peekPx
        var offsetY by remember(travelPx) { mutableFloatStateOf(travelPx) }
        var dragFromHandle by remember { mutableStateOf(false) }
        val backgroundModifier = if (blurActive) {
            Modifier.textureBlur(
                backdrop = backdrop,
                shape = shape,
                blurRadius = 25f,
                colors = BlurDefaults.blurColors(
                    blendColors = listOf(
                        BlendColorEntry(color = sheetColor.copy(0.8f)),
                    ),
                ),
            )
        } else {
            Modifier.background(sheetColor)
        }
        val scope = rememberCoroutineScope()
        val handleZonePx = with(density) { 52.dp.toPx() }
        val handleInteraction = remember { MutableInteractionSource() }
        val handlePressed by handleInteraction.collectIsPressedAsState()
        val handleWidth by animateDpAsState(
            targetValue = if (handlePressed || dragFromHandle) 64.dp else 44.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "handleWidth",
        )

        val progress = if (travelPx > 0f) (1f - offsetY / travelPx).coerceIn(0f, 1f) else 1f
        SideEffect { onExpandProgress(progress) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(expandedHeight)
                .offset { IntOffset(0, offsetY.roundToInt()) }
                .clip(shape)
                .then(backgroundModifier)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        offsetY = (offsetY + delta).coerceIn(0f, travelPx)
                    },
                    onDragStarted = { startPosition ->
                        dragFromHandle = startPosition.y <= handleZonePx
                    },
                    onDragStopped = { velocity ->
                        dragFromHandle = false
                        val projected = offsetY + velocity * 0.15f
                        val target = when {
                            velocity < -500f -> 0f
                            velocity > 500f -> travelPx
                            projected < travelPx / 2f -> 0f
                            else -> travelPx
                        }
                        val start = offsetY
                        scope.launch {
                            animate(
                                initialValue = start,
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = 0.9f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ) { value, _ ->
                                offsetY = value
                            }
                        }
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .graphicsLayer {
                            alpha = ((1f - (progress - 0.55f) / 0.25f)).coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .clickable(
                                interactionSource = handleInteraction,
                                indication = null,
                                onClick = {},
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = handleWidth, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (handlePressed || dragFromHandle) {
                                        if (darkTheme) Color(0xFF7A7A7A) else Color(0xFFA6A6A6)
                                    } else {
                                        if (darkTheme) Color(0xFF4A4A4A) else Color(0xFFCCCCCC)
                                    },
                                ),
                        )
                    }
                }
                tools.chunked(4).forEach { rowTools ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowTools.forEach { tool ->
                            ToolButton(
                                tool = tool,
                                modifier = Modifier.weight(1f),
                                onClick = { onToolClick(tool) },
                            )
                        }
                        repeat(4 - rowTools.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    tool: ProcessingTool,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "toolScale",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(14.dp))
                .background(MiuixTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = tool.label,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = tool.label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
