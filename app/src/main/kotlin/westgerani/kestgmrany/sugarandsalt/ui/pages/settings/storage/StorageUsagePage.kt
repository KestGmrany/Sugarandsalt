/*
 * Copyright 2026 KestGmrany
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.pages.settings.storage

import android.content.Context
import android.widget.Toast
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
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
import westgerani.kestgmrany.sugarandsalt.data.State
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateState
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.component.RiskPromptDialog
import westgerani.kestgmrany.sugarandsalt.ui.component.rememberRiskPrompt
import westgerani.kestgmrany.sugarandsalt.ui.pages.models.toReadableSize
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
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
    var refreshKey by remember { mutableStateOf(0) }
    var cacheCleared by remember { mutableStateOf(false) }
    val risk = rememberRiskPrompt()
    val scope = rememberCoroutineScope()
    val updateAppState = LocalUpdateState.current

    LaunchedEffect(refreshKey) {
        sizes = withContext(Dispatchers.IO) { readStorageSizes(context) }
    }

    val rows = StorageBucket.values()
        .map { bucket -> bucket to (sizes[bucket] ?: 0L) }
        .sortedByDescending { (_, bytes) -> bytes }
    val total = sizes.values.sum()
    val largest = rows.maxOfOrNull { (_, bytes) -> bytes } ?: 0L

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
                            Spacer(modifier = Modifier.height(CardTopPadding))
                            rows.forEach { (bucket, bytes) ->
                                StorageRow(
                                    bucket = bucket,
                                    bytes = bytes,
                                    fraction = if (largest > 0L) {
                                        bytes.toFloat() / largest.toFloat()
                                    } else {
                                        0f
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(CardTopPadding))
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = SidePadding),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(TotalRowHeight)
                                    .padding(horizontal = SidePadding),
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
                item {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            title = stringResource(
                                if (cacheCleared) R.string.storage_cache_cleared else R.string.storage_clear_cache,
                            ),
                            titleColor = BasicComponentDefaults.titleColor(
                                color = MiuixTheme.colorScheme.primary,
                            ),
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                    }
                                    cacheCleared = true
                                    refreshKey += 1
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.storage_cache_cleared),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        )
                    }
                }
                item {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            title = stringResource(R.string.storage_wipe_data),
                            titleColor = BasicComponentDefaults.titleColor(
                                color = MiuixTheme.colorScheme.error,
                            ),
                            onClick = {
                                risk.request(
                                    R.string.storage_wipe_title,
                                    R.string.storage_wipe_desc,
                                ) {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
                                            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                        }
                                        updateAppState { State() }
                                        cacheCleared = false
                                        refreshKey += 1
                                    }
                                }
                            },
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(lazyListState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                trackPadding = contentPadding,
            )
            RiskPromptDialog(state = risk, backdrop = backdrop)
        }
    }
}

@Composable
private fun StorageRow(
    bucket: StorageBucket,
    bytes: Long,
    fraction: Float,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .padding(horizontal = SidePadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(BarHeight)
                .clip(RoundedCornerShape(BarCorner))
                .background(MiuixTheme.colorScheme.secondaryContainer),
        ) {
            if (bytes > 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction.coerceIn(MinVisibleFraction, 1f))
                        .clip(RoundedCornerShape(BarCorner))
                        .background(bucketColor(bucket)),
                )
            }
        }
        Spacer(modifier = Modifier.width(BarTextGap))
        Column(
            modifier = Modifier.width(TextColumnWidth),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = stringResource(bucket.labelRes),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bytes.toReadableSize(),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.End,
                maxLines = 1,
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
private const val MinVisibleFraction = 0.02f
private val CardTopPadding = 8.dp
private val SidePadding = 16.dp
private val RowHeight = 52.dp
private val BarHeight = 12.dp
private val BarCorner = 6.dp
private val BarTextGap = 12.dp
private val TextColumnWidth = 108.dp
private val TotalRowHeight = 56.dp
