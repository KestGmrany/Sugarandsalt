@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

    LaunchedEffect(Unit) {
        sizes = withContext(Dispatchers.IO) { readStorageSizes(context) }
    }

    val orderedBytes = StorageBucket.values().map { bucket -> sizes[bucket] ?: 0L }
    val total = orderedBytes.sum()
    val largest = orderedBytes.maxOrNull() ?: 0L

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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(BarsHeight)
                                    .padding(
                                        top = BarTopPadding,
                                        start = ChartSidePadding,
                                        end = ChartSidePadding,
                                    ),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                StorageBucket.values().forEach { bucket ->
                                    val bytes = sizes[bucket] ?: 0L
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        contentAlignment = Alignment.BottomCenter,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(BarWidth)
                                                .height(barHeight(bytes, largest))
                                                .clip(RoundedCornerShape(BarCorner))
                                                .background(bucketColor(bucket)),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = ChartSidePadding,
                                        end = ChartSidePadding,
                                        top = LabelsTopPadding,
                                        bottom = ChartSpacing,
                                    ),
                            ) {
                                StorageBucket.values().forEach { bucket ->
                                    val bytes = sizes[bucket] ?: 0L
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = stringResource(bucket.labelRes),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme
                                                .onSurfaceVariantSummary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = bytes.toReadableSize(),
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = ChartSidePadding),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(TotalRowHeight)
                                    .padding(horizontal = ChartSidePadding),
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

@Composable
private fun bucketColor(bucket: StorageBucket): Color {
    val colorScheme = MiuixTheme.colorScheme
    return when (bucket) {
        StorageBucket.Models -> colorScheme.primary
        StorageBucket.Cache -> colorScheme.primaryContainer
        StorageBucket.Other -> colorScheme.disabledPrimary
        StorageBucket.App -> colorScheme.onSurfaceVariantSummary
    }
}

private fun barHeight(bytes: Long, largest: Long): Dp {
    if (bytes <= 0L || largest <= 0L) return 0.dp
    val available = BarsHeight - BarTopPadding
    val ratio = (bytes.toFloat() / largest.toFloat()).coerceIn(0f, 1f)
    return (available * ratio).coerceAtLeast(MinBarHeight)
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
private val BarsHeight = 168.dp
private val BarTopPadding = 16.dp
private val BarWidth = 34.dp
private val BarCorner = 10.dp
private val MinBarHeight = 6.dp
private val LabelsTopPadding = 10.dp
private val ChartSidePadding = 16.dp
private val ChartSpacing = 14.dp
private val TotalRowHeight = 56.dp
