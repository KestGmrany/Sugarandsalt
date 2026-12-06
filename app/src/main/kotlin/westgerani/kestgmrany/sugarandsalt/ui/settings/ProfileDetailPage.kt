@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.diagnostics.DiagLog
import westgerani.kestgmrany.sugarandsalt.diagnostics.ProfileEntry
import westgerani.kestgmrany.sugarandsalt.diagnostics.readProfileCsv
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.GlassTipIconButton
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import java.io.File
import java.util.Locale

@Composable
fun ProfileDetailPage(
    name: String,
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
    val file = remember(name) { DiagLog.profileFile(context, name) }
    var entries by remember(name) { mutableStateOf<List<ProfileEntry>>(emptyList()) }

    LaunchedEffect(name) {
        entries = withContext(Dispatchers.IO) { readProfileCsv(file) }
    }

    val totalMicros = entries.sumOf { it.durationMicros }
    val nodeEntries = entries.filter { it.category == "Node" }
    val sessionEntries = entries.filter { it.category != "Node" }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = File(name).nameWithoutExtension.removePrefix("profile_"),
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
                    actions = {
                        GlassTipIconButton(
                            onClick = { shareFile(context, file, ShareCsvMime) },
                            tooltip = stringResource(R.string.diag_profile_share),
                            size = GlassTopAppBarDefaults.ButtonSize,
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Share.toImageVector(),
                                contentDescription = stringResource(R.string.diag_profile_share),
                                modifier = Modifier.size(28.dp),
                            )
                        }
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
                if (entries.isEmpty()) {
                    item(key = "profileEmpty") {
                        SmallTitle(stringResource(R.string.diag_profile_group_ops))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.diag_profile_empty),
                            )
                        }
                    }
                } else {
                    item(key = "profileTimeline") {
                        SmallTitle(stringResource(R.string.diag_profile_group_timeline))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            Waterfall(entries = entries)
                        }
                    }
                    item(key = "profileNodes") {
                        SmallTitle(stringResource(R.string.diag_profile_group_ops))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            EntryRow(
                                event = stringResource(R.string.diag_profile_col_node),
                                operator = stringResource(R.string.diag_profile_col_operator),
                                time = stringResource(R.string.diag_profile_col_time),
                                share = stringResource(R.string.diag_profile_col_share),
                                header = true,
                            )
                            nodeEntries.forEach { entry ->
                                EntryRow(
                                    event = entry.event,
                                    operator = entry.operator,
                                    time = entry.durationMicros.toReadableMicros(),
                                    share = entry.share(totalMicros),
                                )
                            }
                        }
                    }
                    if (sessionEntries.isNotEmpty()) {
                        item(key = "profileSession") {
                            SmallTitle(stringResource(R.string.diag_profile_group_session))
                            Card(
                                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            ) {
                                EntryRow(
                                    event = stringResource(R.string.diag_profile_col_event),
                                    operator = stringResource(R.string.diag_profile_col_category),
                                    time = stringResource(R.string.diag_profile_col_time),
                                    share = stringResource(R.string.diag_profile_col_share),
                                    header = true,
                                )
                                sessionEntries.forEach { entry ->
                                    EntryRow(
                                        event = entry.event,
                                        operator = entry.category,
                                        time = entry.durationMicros.toReadableMicros(),
                                        share = entry.share(totalMicros),
                                    )
                                }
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

@Composable
private fun Waterfall(entries: List<ProfileEntry>) {
    val rows = remember(entries) { buildTimelineRows(entries) }
    if (rows.isEmpty()) return
    val minStart = entries.minOf { it.startMicros }
    val maxEnd = entries.maxOf { it.startMicros + it.durationMicros }
    val span = (maxEnd - minStart).coerceAtLeast(1L)
    var zoom by remember { mutableStateOf(1) }
    val scrollState = rememberScrollState()
    val trackWidth = TrackWidth * zoom
    val chartHeight = rows.fold(AxisHeight) { total, row -> total + LaneHeight * row.lanes + RowGap }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember { TextStyle(fontSize = 9.sp) }
    val axisColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
    val gridColor = MiuixTheme.colorScheme.outline
    val leafFill = MiuixTheme.colorScheme.primary
    val leafText = MiuixTheme.colorScheme.onPrimary
    val containerStroke = MiuixTheme.colorScheme.onSurfaceVariantSummary
    val containerText = MiuixTheme.colorScheme.onSurfaceVariantSummary

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "−",
                modifier = Modifier
                    .clickable { if (zoom > 1) zoom -= 1 }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                style = MiuixTheme.textStyles.button,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                text = "${zoom}x",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
            )
            Text(
                text = "+",
                modifier = Modifier
                    .clickable { if (zoom < MaxZoom) zoom += 1 }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                style = MiuixTheme.textStyles.button,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = span.toReadableMicros(),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
        ) {
            Canvas(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(trackWidth)
                    .height(chartHeight),
            ) {
                val axisPx = AxisHeight.toPx()
                val lanePx = LaneHeight.toPx()
                val rowGapPx = RowGap.toPx()
                val barGapPx = BarGap.toPx()
                val cornerPx = BarCorner.toPx()
                val strokePx = StrokeWidth.toPx()

                for (index in 0 until AxisSteps) {
                    val fraction = index.toFloat() / (AxisSteps - 1)
                    val x = size.width * fraction
                    drawLine(
                        color = gridColor.copy(alpha = GridAlpha),
                        start = Offset(x, axisPx),
                        end = Offset(x, size.height),
                        strokeWidth = 1f,
                    )
                    val layout = textMeasurer.measure(
                        text = AnnotatedString((span * index / (AxisSteps - 1)).toReadableMicros()),
                        style = labelStyle,
                        maxLines = 1,
                    )
                    val labelWidth = layout.size.width.toFloat()
                    val labelLeft = (x - labelWidth / 2f)
                        .coerceIn(0f, (size.width - labelWidth).coerceAtLeast(0f))
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(labelLeft, 0f),
                        color = axisColor,
                    )
                }

                var rowTop = axisPx
                rows.forEach { row ->
                    row.items.forEach { item ->
                        val entry = item.entry
                        val left = (entry.startMicros - minStart).toFloat() / span.toFloat() * size.width
                        val available = (size.width - left).coerceAtLeast(0f)
                        val barWidth = (entry.durationMicros.toFloat() / span.toFloat() * size.width)
                            .coerceAtLeast(MinBarWidth.toPx())
                            .coerceAtMost(available)
                        val top = rowTop + entry.depth * lanePx
                        val barHeight = (lanePx - barGapPx).coerceAtLeast(1f)
                        if (item.hasChildren) {
                            drawRoundRect(
                                color = containerStroke,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = strokePx),
                            )
                        } else {
                            drawRoundRect(
                                color = leafFill,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                            )
                        }
                        val textWidth = barWidth - LabelInset * 2
                        if (textWidth > MinLabelWidth) {
                            val layout = textMeasurer.measure(
                                text = AnnotatedString(entry.event),
                                style = labelStyle,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 1,
                                constraints = Constraints(maxWidth = textWidth.toInt().coerceAtLeast(1)),
                            )
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(left + LabelInset, top + (barHeight - layout.size.height) / 2f),
                                color = if (item.hasChildren) containerText else leafText,
                            )
                        }
                    }
                    rowTop += row.lanes * lanePx + rowGapPx
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    event: String,
    operator: String,
    time: String,
    share: String,
    header: Boolean = false,
) {
    val textColor = if (header) {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = event,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.footnote1,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = operator,
            modifier = Modifier.width(OperatorWidth),
            style = MiuixTheme.textStyles.footnote1,
            color = textColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = time,
            modifier = Modifier.width(DurationWidth),
            style = MiuixTheme.textStyles.footnote1,
            color = textColor,
            textAlign = TextAlign.End,
            maxLines = 1,
        )
        Text(
            text = share,
            modifier = Modifier.width(ShareWidth),
            style = MiuixTheme.textStyles.footnote1,
            color = textColor,
            textAlign = TextAlign.End,
            maxLines = 1,
        )
    }
}

private data class TimelineItem(
    val entry: ProfileEntry,
    val hasChildren: Boolean,
)

private data class TimelineRow(
    val items: List<TimelineItem>,
    val lanes: Int,
)

private fun buildTimelineRows(entries: List<ProfileEntry>): List<TimelineRow> {
    val children = HashMap<Int, MutableList<Int>>()
    entries.forEachIndexed { index, entry ->
        val parent = entry.parentIndex
        if (parent in entries.indices) {
            children.getOrPut(parent) { mutableListOf() }.add(index)
        }
    }
    val rows = ArrayList<TimelineRow>()
    entries.forEachIndexed { index, entry ->
        if (entry.parentIndex in entries.indices) return@forEachIndexed
        val items = ArrayList<TimelineItem>()
        val pending = ArrayDeque<Int>()
        pending.add(index)
        while (pending.isNotEmpty()) {
            val current = pending.removeFirst()
            items.add(
                TimelineItem(
                    entry = entries[current],
                    hasChildren = children[current]?.isNotEmpty() == true,
                ),
            )
            children[current]?.forEach { pending.add(it) }
        }
        rows.add(TimelineRow(items = items, lanes = items.maxOf { it.entry.depth } + 1))
    }
    return rows
}

private fun ProfileEntry.share(totalMicros: Long): String {
    val percent = if (totalMicros > 0L) {
        durationMicros.toDouble() / totalMicros.toDouble() * 100.0
    } else {
        0.0
    }
    return String.format(Locale.US, "%.1f%%", percent)
}

private fun Long.toReadableMicros(): String = when {
    this >= 1_000_000L -> String.format(Locale.US, "%.2f s", this / 1_000_000.0)
    this >= 1_000L -> String.format(Locale.US, "%.1f ms", this / 1_000.0)
    else -> String.format(Locale.US, "%d µs", this)
}

private val TrackWidth = 640.dp
private val AxisHeight = 16.dp
private val LaneHeight = 16.dp
private val RowGap = 8.dp
private val BarGap = 3.dp
private val MinBarWidth = 2.dp
private val MinLabelWidth = 28f
private val LabelInset = 4f
private val BarCorner = 2.dp
private val StrokeWidth = 1.dp
private val OperatorWidth = 62.dp
private val DurationWidth = 66.dp
private val ShareWidth = 46.dp
private const val GridAlpha = 0.5f
private const val MaxZoom = 8
private const val AxisSteps = 5
private const val ShareCsvMime = "text/csv"
