@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import westgerani.kestgmrany.sugarandsalt.ui.component.chart.CylinderChart
import westgerani.kestgmrany.sugarandsalt.ui.component.chart.CylinderChartItem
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

    val darkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val total = sizes.values.sum()
    val chartItems = StorageBucket.values().map { bucket ->
        val bytes = sizes[bucket] ?: 0L
        val share = if (total > 0L) (bytes * 100f / total).toInt() else 0
        CylinderChartItem(
            id = bucket.name,
            label = stringResource(bucket.labelRes),
            valueText = "${bytes.toReadableSize()} · $share%",
            weight = bytes,
            color = bucketColor(bucket, darkSurface),
        )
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
                            if (sizes.isEmpty()) {
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(ChartHeight),
                                )
                            } else {
                                CylinderChart(
                                    items = chartItems,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(ChartHeight)
                                        .padding(horizontal = 8.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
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
}

private fun bucketColor(bucket: StorageBucket, darkSurface: Boolean): Color = when (bucket) {
    StorageBucket.Models -> ModelsColumnColor
    StorageBucket.Cache -> CacheColumnColor
    StorageBucket.Other -> if (darkSurface) OtherColumnColorDark else OtherColumnColor
}

private fun readStorageSizes(context: Context): Map<StorageBucket, Long> {
    val modelsBytes = File(context.filesDir, ModelsDirName).totalBytes()
    val otherBytes = (context.filesDir.totalBytes() - modelsBytes).coerceAtLeast(0L)
    return mapOf(
        StorageBucket.Models to modelsBytes,
        StorageBucket.Cache to context.cacheDir.totalBytes(),
        StorageBucket.Other to otherBytes,
    )
}

private fun File.totalBytes(): Long {
    if (!exists()) return 0L
    if (isFile) return length()
    val children = listFiles() ?: return 0L
    return children.sumOf { it.totalBytes() }
}

private const val ModelsDirName = "models"
private val ChartHeight = 320.dp
private val ModelsColumnColor = Color(0xFF3193FB)
private val CacheColumnColor = Color(0xFFFF963A)
private val OtherColumnColor = Color(0xFF9DA2BC)
private val OtherColumnColorDark = Color(0xFF666F8E)
