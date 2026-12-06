@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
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
import westgerani.kestgmrany.sugarandsalt.diagnostics.readSessionConfig
import westgerani.kestgmrany.sugarandsalt.diagnostics.summarizeByOperator
import westgerani.kestgmrany.sugarandsalt.diagnostics.summarizeByProvider
import westgerani.kestgmrany.sugarandsalt.diagnostics.summarizeMemory
import westgerani.kestgmrany.sugarandsalt.diagnostics.summarizeRuns
import westgerani.kestgmrany.sugarandsalt.diagnostics.OperatorTotal
import westgerani.kestgmrany.sugarandsalt.diagnostics.summarizeSession
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.model.toReadableSize
import westgerani.kestgmrany.sugarandsalt.upscale.NcnnBridge
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.GlassTipIconButton
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import java.io.File
import java.util.Locale
import kotlin.math.ln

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
    var selected by remember(name) { mutableStateOf<ProfileEntry?>(null) }

    LaunchedEffect(name) {
        entries = withContext(Dispatchers.IO) { readProfileCsv(file) }
    }

    val totalMicros = entries.sumOf { it.durationMicros }
    val nodeEntries = entries.filter { it.category == "Node" }
    val session = remember(entries) { summarizeSession(entries) }
    val runs = remember(entries) { summarizeRuns(entries) }
    val operators = remember(entries) { summarizeByOperator(entries) }
    val providers = remember(entries) { summarizeByProvider(entries) }
    val memory = remember(entries) { summarizeMemory(entries, MemoryLimit) }
    val configLines = remember(name) { readSessionConfig(DiagLog.sessionConfigFile(context)) }
    val deviceRows = remember { readDeviceRows() }
    val operatorTotalMicros = operators.sumOf { it.totalMicros }
    val providerTotalMicros = providers.sumOf { it.totalMicros }
    val backend = configLines.firstOrNull { it.first == "backend" }?.second.orEmpty()
    val expectedProvider = expectedProviderOf(backend)
    val fallbackCount = if (expectedProvider.isEmpty()) {
        0
    } else {
        nodeEntries.count { it.provider.isNotEmpty() && it.provider != expectedProvider }
    }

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
                    item(key = "profileProviderWarning") {
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = if (fallbackCount > 0) {
                                    stringResource(
                                        R.string.diag_profile_fallback_warn,
                                        fallbackCount,
                                        nodeEntries.size,
                                        expectedProvider,
                                    )
                                } else {
                                    stringResource(
                                        R.string.diag_profile_fallback_ok,
                                        nodeEntries.size,
                                        expectedProvider.ifEmpty { "-" },
                                    )
                                },
                                titleColor = BasicComponentDefaults.titleColor(
                                    color = if (fallbackCount > 0) {
                                        MiuixTheme.colorScheme.error
                                    } else {
                                        MiuixTheme.colorScheme.primary
                                    },
                                ),
                            )
                        }
                    }
                    item(key = "chartPie") {
                        SmallTitle(stringResource(R.string.diag_chart_pie))
                        CollapsibleCard(title = stringResource(R.string.diag_chart_expand)) {
                            OperatorPieChart(operators = operators, otherLabel = stringResource(R.string.diag_chart_other))
                        }
                    }
                    item(key = "chartTop") {
                        SmallTitle(stringResource(R.string.diag_chart_top))
                        CollapsibleCard(title = stringResource(R.string.diag_chart_expand)) {
                            val top = remember(nodeEntries) {
                                nodeEntries.sortedByDescending { it.durationMicros }.take(TopNodeLimit)
                            }
                            VicoColumnChart(
                                labels = top.map { it.event.take(LabelLength) },
                                values = top.map { it.durationMicros / 1000.0 },
                                valueFormatter = { value -> String.format(Locale.US, "%.1f", value) },
                            )
                        }
                    }
                    item(key = "chartMemory") {
                        SmallTitle(stringResource(R.string.diag_chart_memory))
                        CollapsibleCard(title = stringResource(R.string.diag_chart_expand)) {
                            val top = remember(nodeEntries) {
                                nodeEntries.sortedByDescending { it.outputBytes }.take(TopNodeLimit)
                            }
                            VicoColumnChart(
                                labels = top.map { it.event.take(LabelLength) },
                                values = top.map { it.outputBytes / 1024.0 },
                                valueFormatter = { value -> String.format(Locale.US, "%.0f", value) },
                            )
                        }
                    }
                    item(key = "chartScatter") {
                        SmallTitle(stringResource(R.string.diag_chart_scatter))
                        CollapsibleCard(title = stringResource(R.string.diag_chart_expand)) {
                            TimeVsBytesScatter(
                                entries = nodeEntries,
                                emptyLabel = stringResource(R.string.diag_chart_empty),
                            )
                        }
                    }
                    item(key = "profileSessionSummary") {
                        SmallTitle(stringResource(R.string.diag_profile_group_session))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            SummaryRow(
                                label = stringResource(R.string.diag_profile_session_load),
                                value = session.loadMicros.toReadableMicros(),
                            )
                            SummaryRow(
                                label = stringResource(R.string.diag_profile_session_init),
                                value = session.initMicros.toReadableMicros(),
                            )
                            SummaryRow(
                                label = stringResource(R.string.diag_profile_session_runs),
                                value = session.runCount.toString(),
                            )
                            SummaryRow(
                                label = stringResource(R.string.diag_profile_session_average),
                                value = session.runAverageMicros.toReadableMicros(),
                            )
                            SummaryRow(
                                label = stringResource(R.string.diag_profile_session_min),
                                value = session.runMinMicros.toReadableMicros(),
                            )
                            SummaryRow(
                                label = stringResource(R.string.diag_profile_session_max),
                                value = session.runMaxMicros.toReadableMicros(),
                            )
                            SummaryRow(
                                label = stringResource(R.string.diag_profile_session_total),
                                value = session.runTotalMicros.toReadableMicros(),
                            )
                        }
                    }
                    item(key = "profileOperators") {
                        SmallTitle(stringResource(R.string.diag_profile_group_operators))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            TableRow(
                                cells = listOf(
                                    stringResource(R.string.diag_profile_col_operator),
                                    stringResource(R.string.diag_profile_col_count),
                                    stringResource(R.string.diag_profile_col_time),
                                    stringResource(R.string.diag_profile_col_share),
                                ),
                                widths = OperatorWidths,
                                header = true,
                            )
                            operators.forEach { item ->
                                TableRow(
                                    cells = listOf(
                                        item.operator,
                                        item.count.toString(),
                                        item.totalMicros.toReadableMicros(),
                                        item.totalMicros.shareOf(operatorTotalMicros),
                                    ),
                                    widths = OperatorWidths,
                                )
                            }
                        }
                    }
                    item(key = "profileProviders") {
                        SmallTitle(stringResource(R.string.diag_profile_group_provider))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            TableRow(
                                cells = listOf(
                                    stringResource(R.string.diag_profile_col_provider),
                                    stringResource(R.string.diag_profile_col_count),
                                    stringResource(R.string.diag_profile_col_time),
                                    stringResource(R.string.diag_profile_col_share),
                                ),
                                widths = OperatorWidths,
                                header = true,
                            )
                            providers.forEach { item ->
                                TableRow(
                                    cells = listOf(
                                        item.provider,
                                        item.count.toString(),
                                        item.totalMicros.toReadableMicros(),
                                        item.totalMicros.shareOf(providerTotalMicros),
                                    ),
                                    widths = OperatorWidths,
                                )
                            }
                        }
                    }
                    if (runs.isNotEmpty()) {
                        item(key = "profileRuns") {
                            SmallTitle(stringResource(R.string.diag_profile_group_runs))
                            Card(
                                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            ) {
                                runs.forEachIndexed { index, duration ->
                                    SummaryRow(
                                        label = stringResource(R.string.diag_profile_run_item, index + 1),
                                        value = duration.toReadableMicros(),
                                    )
                                }
                            }
                        }
                    }
                    item(key = "profileMemory") {
                        SmallTitle(stringResource(R.string.diag_profile_group_memory))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            TableRow(
                                cells = listOf(
                                    stringResource(R.string.diag_profile_col_operator),
                                    stringResource(R.string.diag_profile_col_activation),
                                    stringResource(R.string.diag_profile_col_peak),
                                ),
                                widths = MemoryWidths,
                                header = true,
                            )
                            memory.forEach { item ->
                                TableRow(
                                    cells = listOf(
                                        item.operator,
                                        item.activationBytes.toReadableSize(),
                                        item.peakBytes.toReadableSize(),
                                    ),
                                    widths = MemoryWidths,
                                )
                            }
                        }
                    }
                    item(key = "profileNodes") {
                        SmallTitle(stringResource(R.string.diag_profile_group_nodes))
                        CollapsibleCard(title = stringResource(R.string.diag_profile_expand_nodes)) {
                            TableRow(
                                cells = listOf(
                                    stringResource(R.string.diag_profile_col_node),
                                    stringResource(R.string.diag_profile_col_index),
                                    stringResource(R.string.diag_profile_col_operator),
                                    stringResource(R.string.diag_profile_col_time),
                                    stringResource(R.string.diag_profile_col_share),
                                ),
                                widths = NodeWidths,
                                header = true,
                            )
                            nodeEntries.forEach { entry ->
                                TableRow(
                                    cells = listOf(
                                        entry.event,
                                        entry.nodeIndex.toString(),
                                        entry.operator.ifEmpty { "-" },
                                        entry.durationMicros.toReadableMicros(),
                                        entry.durationMicros.shareOf(totalMicros),
                                    ),
                                    widths = NodeWidths,
                                    onClick = { selected = entry },
                                )
                            }
                        }
                    }
                    item(key = "profileMemoryDetail") {
                        SmallTitle(stringResource(R.string.diag_profile_group_memory_detail))
                        CollapsibleCard(title = stringResource(R.string.diag_profile_expand_memory)) {
                            nodeEntries.forEach { entry ->
                                DetailRow(
                                    title = entry.event,
                                    detail = "arena ${entry.arenaHeldBytes.toReadableSize()}" +
                                        " (Δ ${entry.arenaHeldDeltaBytes.toReadableSize()})" +
                                        " · in-use ${entry.inUseBytes.toReadableSize()}" +
                                        " (Δ ${entry.inUseDeltaBytes.toReadableSize()})" +
                                        " · req Δ ${entry.requestedDeltaBytes.toReadableSize()}" +
                                        " · out ${entry.outputBytes.toReadableSize()}" +
                                        " · param ${entry.parameterBytes.toReadableSize()}",
                                )
                            }
                        }
                    }
                    item(key = "profileThreads") {
                        SmallTitle(stringResource(R.string.diag_profile_group_threads))
                        CollapsibleCard(title = stringResource(R.string.diag_profile_expand_threads)) {
                            nodeEntries.forEach { entry ->
                                DetailRow(
                                    title = entry.event,
                                    detail = "pool ${entry.pool.ifEmpty { "-" }}" +
                                        " · core ${entry.core}" +
                                        " · sub ${entry.subThreads} (runs ${entry.subRuns})" +
                                        " · wait ${entry.wait}" +
                                        " · revoke ${entry.waitRevoke}" +
                                        " · block ${entry.blockSize}",
                                )
                            }
                        }
                    }
                    item(key = "profileShapes") {
                        SmallTitle(stringResource(R.string.diag_profile_group_shapes))
                        CollapsibleCard(title = stringResource(R.string.diag_profile_expand_shapes)) {
                            nodeEntries.forEach { entry ->
                                DetailRow(
                                    title = entry.event,
                                    detail = stringResource(
                                        R.string.diag_profile_shape_line,
                                        entry.inputShape.compactShape(),
                                        entry.outputShape.compactShape(),
                                    ),
                                )
                            }
                        }
                    }
                    item(key = "profileDevice") {
                        SmallTitle(stringResource(R.string.diag_profile_group_device))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            deviceRows.forEach { (label, value) ->
                                SummaryRow(label = label, value = value)
                            }
                        }
                    }
                    if (configLines.isNotEmpty()) {
                        item(key = "profileConfig") {
                            SmallTitle(stringResource(R.string.diag_profile_group_config))
                            Card(
                                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            ) {
                                configLines.forEach { (key, value) ->
                                    SummaryRow(label = key, value = value)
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
            selected?.let { entry ->
                NodeDetailDialog(
                    entry = entry,
                    totalMicros = totalMicros,
                    backdrop = backdrop,
                    onDismiss = { selected = null },
                )
            }
        }
    }
}

@Composable
private fun NodeDetailDialog(
    entry: ProfileEntry,
    totalMicros: Long,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop?,
    onDismiss: () -> Unit,
) {
    GlassDialog(
        show = true,
        onDismissRequest = onDismiss,
        backdrop = backdrop,
        title = entry.event,
        maxWidth = 360.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = DialogMaxHeight)
                .verticalScroll(rememberScrollState()),
        ) {
            SummaryRow(stringResource(R.string.diag_profile_col_index), entry.nodeIndex.toString())
            SummaryRow(stringResource(R.string.diag_profile_col_operator), entry.operator.ifEmpty { "-" })
            SummaryRow(stringResource(R.string.diag_profile_col_provider), entry.provider.ifEmpty { "-" })
            SummaryRow(stringResource(R.string.diag_profile_col_time), entry.durationMicros.toReadableMicros())
            SummaryRow(stringResource(R.string.diag_profile_col_share), entry.durationMicros.shareOf(totalMicros))
            SummaryRow(stringResource(R.string.diag_profile_col_input), entry.inputShape.ifEmpty { "-" })
            SummaryRow(stringResource(R.string.diag_profile_col_output), entry.outputShape.ifEmpty { "-" })
            SummaryRow("activation", entry.activationBytes.toReadableSize())
            SummaryRow("peak", entry.peakBytes.toReadableSize())
            SummaryRow("requested", entry.requestedBytes.toReadableSize())
            SummaryRow("arena held", entry.arenaHeldBytes.toReadableSize())
            SummaryRow("arena delta", entry.arenaHeldDeltaBytes.toReadableSize())
            SummaryRow("in use", entry.inUseBytes.toReadableSize())
            SummaryRow("in use delta", entry.inUseDeltaBytes.toReadableSize())
            SummaryRow("requested delta", entry.requestedDeltaBytes.toReadableSize())
            SummaryRow("output bytes", entry.outputBytes.toReadableSize())
            SummaryRow("parameter", entry.parameterBytes.toReadableSize())
            SummaryRow("pool", entry.pool.ifEmpty { "-" })
            SummaryRow("core", entry.core.toString())
            SummaryRow("sub threads", entry.subThreads.toString())
            SummaryRow("sub runs", entry.subRuns.toString())
            SummaryRow("wait", entry.wait.toString())
            SummaryRow("wait revoke", entry.waitRevoke.toString())
            SummaryRow("block size", entry.blockSize.toString())
            SummaryRow("tid", entry.tid.toString())
            SummaryRow("start", entry.startMicros.toReadableMicros())
            SummaryRow("depth", entry.depth.toString())
        }
        Spacer(modifier = Modifier.height(8.dp))
        GlassDialogButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.common_confirm),
                style = MiuixTheme.textStyles.button,
            )
        }
    }
}

@Composable
private fun CollapsibleCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (expanded) "−" else "+",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(content = content)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    widths: List<Dp?>,
    header: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val textColor = if (header) {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cells.forEachIndexed { index, cell ->
            val width = widths.getOrNull(index)
            Text(
                text = cell,
                modifier = if (width == null) Modifier.weight(1f) else Modifier.width(width),
                style = MiuixTheme.textStyles.footnote1,
                color = textColor,
                textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailRow(title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = detail,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

private fun readDeviceRows(): List<Pair<String, String>> {
    val rows = ArrayList<Pair<String, String>>()
    rows.add("Device" to "${Build.MANUFACTURER} ${Build.MODEL}".trim())
    rows.add("Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
    rows.add("ABI" to (Build.SUPPORTED_ABIS.firstOrNull() ?: "-"))
    val cores = try {
        NcnnBridge.cpuCoreCounts()
    } catch (_: Throwable) {
        null
    }
    if (cores != null && cores.isNotEmpty()) {
        rows.add("CPU" to cores.joinToString("+"))
    }
    val gpuCount = try {
        NcnnBridge.gpuCount()
    } catch (_: Throwable) {
        0
    }
    val gpu = if (gpuCount > 0) {
        try {
            NcnnBridge.gpuName(0)
        } catch (_: Throwable) {
            ""
        }
    } else {
        ""
    }
    rows.add("GPU" to gpu.ifEmpty { "-" })
    return rows
}

private fun expectedProviderOf(backend: String): String = when (backend) {
    "Cpu" -> "CPUExecutionProvider"
    "Xnnpack" -> "XnnpackExecutionProvider"
    "Nnapi" -> "NnapiExecutionProvider"
    else -> ""
}

private fun String.compactShape(): String {
    if (isEmpty()) return "-"
    val parts = split(' ', limit = 2)
    val type = parts.firstOrNull().orEmpty()
    val dims = parts.getOrNull(1)?.replace('x', '×').orEmpty()
    val shortType = when (type) {
        "float" -> "f32"
        "float16" -> "f16"
        "double" -> "f64"
        "int64" -> "i64"
        "int32" -> "i32"
        "int8" -> "i8"
        "uint8" -> "u8"
        "bfloat16" -> "bf16"
        else -> type
    }
    return if (dims.isEmpty()) shortType else "$shortType $dims"
}

private fun Long.shareOf(total: Long): String {
    val percent = if (total > 0L) toDouble() / total.toDouble() * 100.0 else 0.0
    return String.format(Locale.US, "%.1f%%", percent)
}

private fun Long.toReadableMicros(): String = when {
    this >= 1_000_000L -> String.format(Locale.US, "%.2f s", this / 1_000_000.0)
    this >= 1_000L -> String.format(Locale.US, "%.1f ms", this / 1_000.0)
    else -> String.format(Locale.US, "%d µs", this)
}

private val OperatorWidths = listOf(null, 44.dp, 66.dp, 46.dp)
private val MemoryWidths = listOf(null, 76.dp, 76.dp)
private val NodeWidths = listOf(null, 30.dp, 48.dp, 58.dp, 40.dp)
private val DialogMaxHeight = 380.dp
private const val MemoryLimit = 20
private const val ShareCsvMime = "text/csv"

@Composable
private fun VicoColumnChart(
    labels: List<String>,
    values: List<Double>,
    valueFormatter: (Double) -> String,
) {
    if (labels.isEmpty() || values.isEmpty()) return
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(labels, values) {
        modelProducer.runTransaction {
            columnModel {
                series(x = values.indices.toList(), y = values)
            }
        }
    }
    val bottomFormatter = remember(labels) {
        CartesianValueFormatter { _, value, _ -> labels.getOrElse(value.toInt()) { "" } }
    }
    val startFormatter = remember(valueFormatter) {
        CartesianValueFormatter { _, value, _ -> valueFormatter(value) }
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(valueFormatter = startFormatter),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = bottomFormatter,
                labelRotationDegrees = 90f,
            ),
        ),
        modelProducer = modelProducer,
        modifier = Modifier
            .fillMaxWidth()
            .height(ChartHeight),
    )
}

@Composable
private fun OperatorPieChart(operators: List<OperatorTotal>, otherLabel: String) {
    val total = operators.sumOf { it.totalMicros }
    if (total <= 0L) return
    val slices = ArrayList<Pair<String, Float>>()
    operators.take(PieSlices).forEach { item ->
        slices.add((item.operator.ifEmpty { "-" }) to item.totalMicros.toFloat() / total.toFloat())
    }
    val rest = operators.drop(PieSlices).sumOf { it.totalMicros }
    if (rest > 0L) {
        slices.add(otherLabel to rest.toFloat() / total.toFloat())
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(PieSize)) {
            var startAngle = -90f
            slices.forEachIndexed { index, slice ->
                val sweep = slice.second * 360f
                drawArc(
                    color = ChartPalette[index % ChartPalette.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                )
                startAngle += sweep
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            slices.forEachIndexed { index, slice ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = ChartPalette[index % ChartPalette.size],
                                shape = RoundedCornerShape(4.dp),
                            ),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = slice.first,
                        modifier = Modifier.weight(1f),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%%", slice.second * 100f),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeVsBytesScatter(entries: List<ProfileEntry>, emptyLabel: String) {
    val points = remember(entries) {
        entries.filter { it.category == "Node" && it.outputBytes > 0L && it.durationMicros > 0L }
    }
    if (points.size < 2) {
        Text(
            text = emptyLabel,
            modifier = Modifier.padding(16.dp),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        return
    }
    val minX = ln(points.minOf { it.outputBytes }.toDouble().coerceAtLeast(1.0))
    val maxX = ln(points.maxOf { it.outputBytes }.toDouble().coerceAtLeast(1.0))
    val minY = ln(points.minOf { it.durationMicros }.toDouble().coerceAtLeast(1.0))
    val maxY = ln(points.maxOf { it.durationMicros }.toDouble().coerceAtLeast(1.0))
    val spanX = (maxX - minX).takeIf { it > 0.0 }
    val spanY = (maxY - minY).takeIf { it > 0.0 }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(ScatterHeight),
        ) {
            val axisColor = Color(0x33000000)
            drawLine(axisColor, Offset(0f, size.height), Offset(size.width, size.height), 1f)
            drawLine(axisColor, Offset(0f, 0f), Offset(0f, size.height), 1f)
            points.forEach { entry ->
                val rawX = ln(entry.outputBytes.toDouble().coerceAtLeast(1.0))
                val rawY = ln(entry.durationMicros.toDouble().coerceAtLeast(1.0))
                val fractionX = if (spanX == null) 0.5f else ((rawX - minX) / spanX).toFloat()
                val fractionY = if (spanY == null) 0.5f else ((rawY - minY) / spanY).toFloat()
                val x = fractionX.coerceIn(0f, 1f) * (size.width - 4f) + 2f
                val y = size.height - (fractionY.coerceIn(0f, 1f) * (size.height - 4f) + 2f)
                drawCircle(
                    color = ChartPalette[(entry.operator.hashCode() and 0x7FFFFFFF) % ChartPalette.size],
                    radius = 3.dp.toPx(),
                    center = Offset(x, y),
                )
            }
        }
        Text(
            text = stringResource(R.string.diag_chart_scatter_axis),
            modifier = Modifier.padding(top = 6.dp),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

private val ChartPalette = listOf(
    Color(0xFF338FE4),
    Color(0xFF4CAF50),
    Color(0xFFFF9800),
    Color(0xFFE91E63),
    Color(0xFF9C27B0),
    Color(0xFF00BCD4),
    Color(0xFF795548),
)
private val PieSize = 120.dp
private val ChartHeight = 220.dp
private val ScatterHeight = 200.dp
private const val PieSlices = 6
private const val TopNodeLimit = 20
private const val LabelLength = 12
