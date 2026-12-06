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

package westgerani.kestgmrany.sugarandsalt.ui.pages.settings.onnx.diagnostics

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import android.content.Intent
import androidx.core.content.FileProvider
import westgerani.kestgmrany.sugarandsalt.diagnostics.DiagLog
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.LocalState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateState
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.component.NoticeTipCard
import westgerani.kestgmrany.sugarandsalt.ui.pages.models.toReadableSize
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleLogLevelOptions
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleLogVerbosityOptions
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop

@Composable
fun DiagnosticsLogPage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val appState = LocalState.current
    val updateAppState = LocalUpdateState.current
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
    var logs by remember { mutableStateOf<List<File>>(emptyList()) }
    var profiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var refreshKey by remember { mutableStateOf(0) }
    var saved by remember { mutableStateOf<Set<String>>(emptySet()) }
    var seeded by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        while (true) {
            val snapshot = withContext(Dispatchers.IO) {
                DiagLog.logFiles(context) to DiagLog.profileFiles(context)
            }
            logs = snapshot.first
            profiles = snapshot.second
            if (!seeded) {
                seeded = true
                val names = (snapshot.first + snapshot.second).map { it.name }
                saved = withContext(Dispatchers.IO) { names.filter { inDownloads(context, it) }.toSet() }
            }
            delay(RefreshInterval)
        }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = stringResource(R.string.diag_log_title),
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
                item(key = "diagNotice") {
                    NoticeTipCard(stringResource(R.string.diag_save_notice))
                }
                item(key = "diagSettings") {
                    SmallTitle(stringResource(R.string.onnx_group_diagnostics))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_log_level),
                            summary = stringResource(R.string.onnx_log_level_desc),
                            items = UpscaleLogLevelOptions,
                            selectedIndex = appState.upscaleLogLevel
                                .coerceIn(0, UpscaleLogLevelOptions.lastIndex),
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleLogLevel = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_log_verbosity),
                            summary = stringResource(R.string.onnx_log_verbosity_desc),
                            items = UpscaleLogVerbosityOptions,
                            selectedIndex = appState.upscaleLogVerbosity
                                .coerceIn(0, UpscaleLogVerbosityOptions.lastIndex),
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleLogVerbosity = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_profiling_title),
                            summary = stringResource(R.string.onnx_profiling),
                            checked = appState.upscaleProfiling,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleProfiling = it) } },
                        )
                    }
                }
                item(key = "diagLogs") {
                    SmallTitle(stringResource(R.string.diag_log_group_output))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        if (logs.isEmpty()) {
                            BasicComponent(
                                title = stringResource(R.string.diag_log_files_empty),
                            )
                        } else {
                            logs.forEach { file ->
                                BasicComponent(
                                    startAction = {
                                        Icon(
                                            modifier = Modifier.padding(end = 16.dp),
                                            painter = painterResource(R.drawable.log),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                        )
                                    },
                                    endActions = {
                                        TextButton(
                                            text = stringResource(R.string.diag_file_view),
                                            onClick = { navigator.push(Route.LogView(file.name)) },
                                            colors = ButtonDefaults.textButtonColors(
                                                color = MiuixTheme.colorScheme.tertiaryContainer,
                                                textColor = MiuixTheme.colorScheme.onTertiaryContainer,
                                                disabledColor = MiuixTheme.colorScheme.tertiaryContainer,
                                                disabledTextColor = MiuixTheme.colorScheme.onTertiaryContainer,
                                            ),
                                            cornerRadius = ViewButtonCorner,
                                            minWidth = ViewButtonMinWidth,
                                            minHeight = ViewButtonMinHeight,
                                            insideMargin = ViewButtonMargin,
                                        )
                                    },
                                    onClick = {},
                                ) {
                                    Text(
                                        text = file.nameWithoutExtension.removePrefix("log_"),
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = file.length().toReadableSize(),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "diagProfiles") {
                    SmallTitle(stringResource(R.string.diag_log_group_profiles))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        if (profiles.isEmpty()) {
                            BasicComponent(
                                title = stringResource(R.string.diag_log_profiles_empty),
                            )
                        } else {
                            profiles.forEach { file ->
                                BasicComponent(
                                    startAction = {
                                        Icon(
                                            modifier = Modifier.padding(end = 16.dp),
                                            painter = painterResource(R.drawable.csv),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                        )
                                    },
                                    endActions = {
                                        TextButton(
                                            text = stringResource(
                                                if (file.name in saved) {
                                                    R.string.diag_file_saved
                                                } else {
                                                    R.string.diag_file_save
                                                },
                                            ),
                                            enabled = file.name !in saved,
                                            onClick = {
                                                if (saveFile(context, file, CsvMime)) {
                                                    saved = saved + file.name
                                                }
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                color = MiuixTheme.colorScheme.tertiaryContainer,
                                                textColor = MiuixTheme.colorScheme.onTertiaryContainer,
                                                disabledColor = MiuixTheme.colorScheme.tertiaryContainer,
                                                disabledTextColor = MiuixTheme.colorScheme.onTertiaryContainer,
                                            ),
                                            cornerRadius = ViewButtonCorner,
                                            minWidth = ViewButtonMinWidth,
                                            minHeight = ViewButtonMinHeight,
                                            insideMargin = ViewButtonMargin,
                                        )
                                    },
                                    onClick = {},
                                ) {
                                    Text(
                                        text = file.nameWithoutExtension.removePrefix("profile_"),
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = file.length().toReadableSize(),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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

internal fun shareFile(context: Context, file: File, mimeType: String) {
    if (!file.exists()) return
    try {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    } catch (_: Throwable) {
    }
}

internal fun saveFile(context: Context, file: File, mimeType: String): Boolean {
    if (!file.exists()) return false
    if (inDownloads(context, file.name)) return true
    return try {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            false
        } else {
            resolver.openOutputStream(uri)?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            }
            Toast.makeText(context, context.getString(R.string.diag_file_saved), Toast.LENGTH_SHORT).show()
            true
        }
    } catch (_: Throwable) {
        false
    }
}


internal fun inDownloads(context: Context, name: String): Boolean {
    val projection = arrayOf(MediaStore.MediaColumns._ID)
    val selection = MediaStore.MediaColumns.DISPLAY_NAME + " = ?"
    return try {
        context.contentResolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            arrayOf(name),
            null,
        )?.use { cursor -> cursor.count > 0 } ?: false
    } catch (_: Throwable) {
        false
    }
}

private const val RefreshInterval = 2000L
private const val CsvMime = "text/csv"
private const val LogMime = "text/plain"
private val ViewButtonCorner = 18.dp
private val ViewButtonMinWidth = 56.dp
private val ViewButtonMinHeight = 36.dp
private val ViewButtonMargin = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
