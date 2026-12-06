@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
                            Timeline(entries = entries)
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
private fun Timeline(entries: List<ProfileEntry>) {
    val minStart = entries.minOf { it.startMicros }
    val maxEnd = entries.maxOf { it.startMicros + it.durationMicros }
    val span = (maxEnd - minStart).coerceAtLeast(1L)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.width(TimelineWidth)) {
            entries.forEach { entry ->
                val entryColor = if (entry.category == "Node") {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.disabledPrimary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TimelineRowHeight)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.event,
                        modifier = Modifier
                            .width(LabelWidth)
                            .padding(start = (entry.depth * DepthIndent).dp),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Canvas(
                        modifier = Modifier
                            .width(TrackWidth)
                            .height(BarHeight),
                    ) {
                        val left = (entry.startMicros - minStart).toFloat() / span.toFloat() * size.width
                        val available = (size.width - left).coerceAtLeast(0f)
                        val barWidth = (entry.durationMicros.toFloat() / span.toFloat() * size.width)
                            .coerceAtLeast(MinBarWidth.toPx())
                            .coerceAtMost(available)
                        drawRoundRect(
                            color = entryColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(BarCorner.toPx(), BarCorner.toPx()),
                        )
                    }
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

private val LabelWidth = 132.dp
private val TrackWidth = 640.dp
private val TimelineWidth = 784.dp
private val TimelineRowHeight = 20.dp
private val BarHeight = 10.dp
private val MinBarWidth = 2.dp
private val BarCorner = 3.dp
private val OperatorWidth = 62.dp
private val DurationWidth = 66.dp
private val ShareWidth = 46.dp
private const val DepthIndent = 8
private const val ShareCsvMime = "text/csv"
