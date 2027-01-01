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

package westgerani.kestgmrany.sugarandsalt.ui.pages.settings

import android.widget.Toast

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateState
import westgerani.kestgmrany.sugarandsalt.net.UpdateCheckResult
import westgerani.kestgmrany.sugarandsalt.net.UpdateChecker
import westgerani.kestgmrany.sugarandsalt.net.UpdateDownloadResult
import westgerani.kestgmrany.sugarandsalt.net.UpdateDownloader
import westgerani.kestgmrany.sugarandsalt.ui.component.UpdateAvailableDialog
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R

@Composable
fun SettingsPage(
    padding: PaddingValues,
) {
    val isWideScreen = LocalIsWideScreen.current
    val navigator = LocalNavigator.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = stringResource(R.string.settings_title),
                    showTopAppBar = true,
                    isWideScreen = isWideScreen,
                    scrollBehavior = topAppBarScrollBehavior,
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
        SettingsContent(
            padding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding(),
            ),
            topAppBarScrollBehavior = topAppBarScrollBehavior,
            lazyListState = lazyListState,
            backdrop = backdrop,
        )
    }
}

@Composable
private fun SettingsContent(
    padding: PaddingValues,
    topAppBarScrollBehavior: ScrollBehavior,
    lazyListState: LazyListState,
    backdrop: LayerBackdrop?,
) {
    val isWideScreen = LocalIsWideScreen.current
    val navigator = LocalNavigator.current
    val appState = LocalState.current
    val updateAppState = LocalUpdateState.current
    val context = LocalContext.current
    val currentVersion = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    // Android 13+ needs the runtime notification permission for the download progress notice.
    val notificationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    val ensureNotificationPermission: () -> Unit = {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val checkForUpdate: () -> Unit = {
        if (updateState !is UpdateCheckState.Checking) {
            updateState = UpdateCheckState.Checking
            scope.launch {
                updateState = when (val result = UpdateChecker.check(currentVersion)) {
                    is UpdateCheckResult.Available ->
                        UpdateCheckState.HaveUpdate(result.latest, result.url, result.packageSize)
                    is UpdateCheckResult.Latest -> UpdateCheckState.UpToDate
                    is UpdateCheckResult.Failed -> UpdateCheckState.Failed(result.reason)
                }
            }
        }
    }
    // Coming back from the "install unknown apps" page: the APK that was already downloaded is
    // handed to the installer right away, no second download and no extra tap.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !downloading &&
                UpdateDownloader.isAwaitingPermission() &&
                UpdateDownloader.resumePendingInstall(context)
            ) {
                Toast.makeText(
                    context,
                    context.getString(R.string.update_dialog_confirm_install),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // A detected update opens the dialog on its own; the row click only re-triggers the check.
    LaunchedEffect(updateState) {
        if (updateState is UpdateCheckState.HaveUpdate) {
            showUpdateDialog = true
        }
    }
    // Once a newer version is already known, tapping the row reopens the dialog directly instead
    // of running another round of the spinner and network check.
    val onUpdateRowClick: () -> Unit = {
        if (updateState is UpdateCheckState.HaveUpdate) {
            showUpdateDialog = true
        } else {
            checkForUpdate()
        }
    }

    val contentPadding = pageContentPadding(padding, padding)
    Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
        LazyColumn(
            state = lazyListState,
            overscrollEffect = null,
            modifier = Modifier.pageScrollModifiers(
                true,
                true,
                topAppBarScrollBehavior,
            ),
            contentPadding = contentPadding,
        ) {
            item(key = "settingsPersonalization") {
                SmallTitle(stringResource(R.string.settings_personalization))
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                ) {
                    AdaptiveDropdownPreference(
                        backdrop = backdrop,
                        title = stringResource(R.string.theme_mode),
                        items = ThemeModeRes.map { stringResource(it) },
                        selectedIndex = appState.colorMode.coerceIn(0, 2),
                        onSelectedIndexChange = { updateAppState { state -> state.copy(colorMode = it) } },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.theme_blur),
                        checked = appState.blurEnabled,
                        onCheckedChange = { value ->
                            updateAppState { state -> state.copy(blurEnabled = value) }
                        },
                    )
                    AdaptiveDropdownPreference(
                        backdrop = backdrop,
                        title = stringResource(R.string.settings_language),
                        items = LanguageOptions.map { stringResource(it) },
                        selectedIndex = appState.language.coerceIn(0, 2),
                        onSelectedIndexChange = { index ->
                            updateAppState { state -> state.copy(language = index) }
                        },
                    )
                }
            }
            item(key = "settingsPostProcessing") {
                SmallTitle(stringResource(R.string.settings_post_processing))
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                ) {
                    SwitchPreference(
                        title = stringResource(R.string.processing_auto_crop),
                        summary = stringResource(R.string.processing_auto_crop_desc),
                        checked = appState.mattingAutoCrop,
                        onCheckedChange = { value ->
                            updateAppState { state -> state.copy(mattingAutoCrop = value) }
                        },
                    )
                }
            }
            item(key = "settingsEngines") {
                SmallTitle(stringResource(R.string.settings_engines))
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                ) {
                    ArrowPreference(
                        title = "ONNX Runtime",
                        summary = stringResource(R.string.settings_onnx_desc),
                        onClick = { navigator.push(Route.OnnxSettings) },
                    )
                }
            }
            item(key = "settingsOther") {
                SmallTitle(stringResource(R.string.settings_other))
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                ) {
                    ArrowPreference(
                        title = stringResource(R.string.settings_about),
                        onClick = { navigator.push(Route.About) },
                    )
                    ArrowPreference(
                        title = stringResource(R.string.settings_update),
                        summary = stringResource(R.string.settings_update_current, currentVersion),
                        endActions = {
                            when (val state = updateState) {
                                is UpdateCheckState.HaveUpdate -> Text(
                                    text = stringResource(R.string.settings_update_available),
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = MiuixTheme.colorScheme.primary,
                                )
                                is UpdateCheckState.UpToDate -> Text(
                                    text = stringResource(R.string.settings_update_latest),
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                                is UpdateCheckState.Checking -> CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                is UpdateCheckState.Failed -> Text(
                                    text = stringResource(R.string.settings_update_failed),
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                                UpdateCheckState.Idle -> Unit
                            }
                        },
                        onClick = onUpdateRowClick,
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
        (updateState as? UpdateCheckState.HaveUpdate)?.let { haveUpdate ->
            UpdateAvailableDialog(
                show = showUpdateDialog,
                version = haveUpdate.latest,
                packageSize = haveUpdate.packageSize?.let { formatPackageSize(it) },
                backdrop = backdrop,
                onDismissRequest = { showUpdateDialog = false },
                onDownload = {
                    showUpdateDialog = false
                    val url = haveUpdate.url
                    if (url.isNotBlank() && !downloading) {
                        downloading = true
                        ensureNotificationPermission()
                        scope.launch {
                            val fileName = url.substringAfterLast('/').takeIf { it.endsWith(".apk") }
                                ?: "Sugarandsalt-${haveUpdate.latest}.apk"
                            val result = UpdateDownloader.download(context, url, fileName)
                            downloading = false
                            if (result is UpdateDownloadResult.Ready) {
                                when (UpdateDownloader.install(context, result.file)) {
                                    is UpdateDownloader.InstallOutcome.Started -> Unit
                                    is UpdateDownloader.InstallOutcome.PermissionRequired ->
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.update_dialog_grant_install),
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    is UpdateDownloader.InstallOutcome.Failed ->
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.update_dialog_install_failed),
                                            Toast.LENGTH_LONG,
                                        ).show()
                                }
                            } else {
                                val reason = (result as? UpdateDownloadResult.Failed)?.reason.orEmpty()
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.update_dialog_download_failed, reason),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }
                },
                onViewChangelog = {
                    showUpdateDialog = false
                    try {
                        uriHandler.openUri(RELEASES_PAGE_URL)
                    } catch (_: Throwable) {
                    }
                },
            )
        }
    }
}


private val LanguageOptions = listOf(R.string.language_system, R.string.language_zh, R.string.language_en)

private val ThemeModeRes = listOf(R.string.theme_follow_system, R.string.theme_light, R.string.theme_dark)

private const val RELEASES_PAGE_URL = "https://github.com/KestGmrany/Sugarandsalt/releases"

/** Renders a release asset size as megabytes with one decimal place, e.g. 12.4MB. */
private fun formatPackageSize(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return String.format(java.util.Locale.US, "%.1fMB", megabytes)
}

private sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class HaveUpdate(
        val latest: String,
        val url: String,
        val packageSize: Long? = null,
    ) : UpdateCheckState
    data class Failed(val reason: String) : UpdateCheckState
}
