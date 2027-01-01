/*
 * Copyright 2026 KestGmrany
 * Portions derived from Miuix (https://github.com/compose-miuix-ui/miuix),
 * Copyright the Miuix authors, licensed under the Apache License, Version 2.0.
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

package westgerani.kestgmrany.sugarandsalt

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.launch
import westgerani.kestgmrany.sugarandsalt.net.UpdateCheckState
import westgerani.kestgmrany.sugarandsalt.net.UpdateDownloadResult
import westgerani.kestgmrany.sugarandsalt.net.UpdateDownloader
import westgerani.kestgmrany.sugarandsalt.ui.component.UpdateAvailableDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.data.State
import westgerani.kestgmrany.sugarandsalt.data.StateStore
import westgerani.kestgmrany.sugarandsalt.net.UpdateController
import westgerani.kestgmrany.sugarandsalt.ui.navigation.AppNavHost
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Navigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.HomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.LocalHomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.pages.welcome.WelcomePage
import westgerani.kestgmrany.sugarandsalt.ui.theme.AppTheme
import westgerani.kestgmrany.sugarandsalt.ui.utils.LocalAppPageInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.LocalTopLayer
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayerHost
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayerState
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberAppPageInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.shouldShowSplitPane

val LocalIsWideScreen = staticCompositionLocalOf { false }

val LocalState = compositionLocalOf<State> {
    error("No State provided!")
}

val LocalUpdateState = staticCompositionLocalOf<((State) -> State) -> Unit> {
    error("No State updater provided!")
}

val LocalUpdateController = staticCompositionLocalOf<UpdateController?> { null }

@Composable
fun App(
    padding: PaddingValues = PaddingValues(0.dp),
    onColorModeChange: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    var state by remember { mutableStateOf(StateStore.load(context)) }
    val updateState: ((State) -> State) -> Unit = remember {
        { transform -> state = transform(state) }
    }

    // Switching the app language without restarting the activity: build a configuration for
    // the requested locale and hand the resulting resources to Compose through LocalContext
    // and LocalConfiguration, so every stringResource picks them up on recomposition.
    val localizedResources = remember(context, baseConfiguration, state.language) {
        val locales = when (state.language) {
            1 -> LocaleList.forLanguageTags("zh-CN")
            2 -> LocaleList.forLanguageTags("en")
            else -> Resources.getSystem().configuration.locales
        }
        val configuration = Configuration(baseConfiguration).apply {
            setLocales(locales)
        }
        context.createConfigurationContext(configuration).resources
    }
    val localizedContext = remember(context, localizedResources) {
        LocalizedContext(context, localizedResources)
    }
    val localizedConfiguration = remember(localizedResources) {
        localizedResources.configuration
    }

    LaunchedEffect(state) {
        StateStore.save(context, state)
    }

    val updateScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val updateController = remember {
        UpdateController(
            scope = updateScope,
            currentVersion = {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            },
            ignoredVersion = { state.ignoredUpdateVersion },
            rememberIgnoredVersion = { version ->
                state = state.copy(ignoredUpdateVersion = version)
            },
            offeredVersion = { state.updateOfferedVersion },
            promptCountStore = { state.updatePromptCount },
            rememberPromptCount = { version, count ->
                state = state.copy(updateOfferedVersion = version, updatePromptCount = count)
            },
        )
    }

    val currentOnColorModeChange by rememberUpdatedState(onColorModeChange)
    LaunchedEffect(Unit) {
        snapshotFlow { state.colorMode }
            .drop(1)
            .collect { currentOnColorModeChange?.invoke(it) }
    }

    AppTheme(
        colorMode = state.colorMode,
    ) {
        CompositionLocalProvider(
            LocalState provides state,
            LocalUpdateState provides updateState,
            LocalUpdateController provides updateController,
            LocalSquircleEnabled provides true,
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedConfiguration,
        ) {
            AppShell(padding = padding)
        }
    }
}

@Composable
private fun AppShell(padding: PaddingValues) {
    val state = LocalState.current
    val updateAppState = LocalUpdateState.current
    val updateController = LocalUpdateController.current
    val appContext = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(-1) }
    val downloadScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    // Android 13+ needs the runtime permission for the download progress notification.
    val notificationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    val requestNotificationPermission: () -> Unit = {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // Automatic update check on launch, once the terms are accepted.
    LaunchedEffect(state.acceptedTerms) {
        if (state.acceptedTerms) updateController?.autoCheck()
    }

    val backStack = rememberNavBackStack<Route>(Route.Main)
    val navigator = remember { Navigator(backStack) }
    val topLayerState = remember { TopLayerState() }
    val homeImageState = remember { HomeImageState() }

    // The welcome screen is an overlay above the navigator, not a route: once accepted it plays
    // its own exit animation and only then reveals the home page underneath.
    var showWelcome by remember { mutableStateOf(!state.acceptedTerms) }
    var showHome by remember { mutableStateOf(state.acceptedTerms) }
    LaunchedEffect(showWelcome) {
        if (!showWelcome) {
            // Wait for the welcome exit fade to finish before the home page starts fading in.
            delay(WelcomeExitMillis.toLong())
            showHome = true
        }
    }
    // The notification permission is requested once the home page is actually visible, so the
    // system dialog does not cover the welcome screen right after the terms were accepted.
    var askedNotificationPermission by remember { mutableStateOf(false) }
    LaunchedEffect(showHome) {
        if (showHome && !askedNotificationPermission) {
            askedNotificationPermission = true
            requestNotificationPermission()
        }
    }

    val isWideScreen = shouldShowSplitPane()

    val pageInsets = rememberAppPageInsets(
        hostPadding = padding,
        startAlreadyReserved = isWideScreen,
        overlayStart = { 0.dp },
        searchTop = { 0.dp },
    )

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalIsWideScreen provides isWideScreen,
        LocalAppPageInsets provides pageInsets,
        LocalTopLayer provides topLayerState,
        LocalHomeImageState provides homeImageState,
    ) {
        val navCornerRadius = if (isWideScreen) 0.dp else rememberNavSystemCornerRadius()
        val backdropColor = MiuixTheme.colorScheme.surface
        val effects = remember(navCornerRadius, backdropColor) {
            NavDisplayEffects(
                enableCornerClip = true,
                cornerClipRadius = navCornerRadius,
                cornerClipMode = NavCornerClipMode.Leading,
                dimAmount = 0.5f,
                blockInputDuringTransition = false,
                backdropColor = backdropColor,
            )
        }
        val navTransition = NavTransitions.MiuixDefault
        val swipeBackDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
            NavSwipeDirection.RightToLeft
        } else {
            NavSwipeDirection.LeftToRight
        }

        val homeAlpha by animateFloatAsState(
            targetValue = if (showHome) 1f else 0f,
            animationSpec = tween(HomeEnterMillis),
            label = "homeAlpha",
        )
        // The outermost Scaffold hosts the miuix overlay dialogs. Without it LocalRootDialogStates
        // has no host, so a GlassDialog composed here (like the global update prompt) never shows.
        Scaffold { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isWideScreen) Modifier.clipToBounds() else Modifier),
        ) {
            // The home page stays fully transparent until the welcome screen has finished fading
            // out, so the handover is a fade-out then fade-in rather than an overlap.
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = homeAlpha
                },
            ) {
                AppNavHost(
                    backStack = backStack,
                    navigator = navigator,
                    transition = navTransition,
                    effects = effects,
                    swipeBackDirection = swipeBackDirection,
                    padding = padding,
                )
                TopLayerHost(state = topLayerState)
                val controller = updateController
                val haveUpdate = controller?.state as? UpdateCheckState.HaveUpdate
                if (controller != null && haveUpdate != null) {
                    UpdateAvailableDialog(
                        show = controller.showDialog,
                        version = haveUpdate.latest,
                        packageSize = haveUpdate.packageSize?.let { formatPackageSize(it) },
                        backdrop = null,
                        progress = progress,
                        ignoreLabel = if (controller.ignoreOffered) {
                            androidx.compose.ui.res.stringResource(
                                westgerani.kestgmrany.sugarandsalt.R.string.update_dialog_ignore,
                            )
                        } else {
                            ""
                        },
                        onDismissRequest = {
                            if (controller.ignoreOffered) controller.onIgnoreVersion() else controller.onNotNow()
                        },
                        onDownload = {
                            val url = haveUpdate.url
                            if (url.isNotBlank() && !downloading) {
                                downloading = true
                                progress = 0
                                requestNotificationPermission()
                                downloadScope.launch {
                                    // The asset name is percent-encoded in the url; decode it so the
                                    // notification and cache file read like the release asset.
                                    val fileName = runCatching {
                                        java.net.URLDecoder.decode(
                                            url.substringAfterLast('/'),
                                            "UTF-8",
                                        )
                                    }.getOrNull()
                                        ?.takeIf { it.endsWith(".apk") }
                                        ?: "砂糖と塩-${haveUpdate.latest}.apk"
                                    val result = UpdateDownloader.download(appContext, url, fileName) { percent ->
                                        // The callback runs on an IO thread, keep the state write on main.
                                        scope.launch(Dispatchers.Main) { progress = percent }
                                    }
                                    downloading = false
                                    progress = -1
                                    controller.onDownloadFinished()
                                    if (result is UpdateDownloadResult.Ready) {
                                        UpdateDownloader.install(appContext, result.file)
                                    }
                                }
                            }
                        },
                        onViewChangelog = {
                            controller.dismissDialog()
                            try {
                                uriHandler.openUri(RELEASES_PAGE_URL)
                            } catch (_: Throwable) {
                            }
                        },
                    )
                }
            }
            AnimatedVisibility(
                visible = showWelcome,
                enter = EnterTransition.None,
                exit = fadeOut(tween(WelcomeExitMillis)),
            ) {
                // Swallow taps so the home page underneath never receives them while visible.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    WelcomePage(
                        onAccept = {
                            updateAppState { it.copy(acceptedTerms = true) }
                            showWelcome = false
                        },
                    )
                }
            }
        }
        }
    }
}

private const val WelcomeExitMillis = 260
private const val HomeEnterMillis = 200

private class LocalizedContext(
    base: Context,
    private val localizedResources: Resources,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

private const val RELEASES_PAGE_URL = "https://github.com/KestGmrany/Sugarandsalt/releases"

/** Renders a release asset size as megabytes with one decimal place, e.g. 12.4MB. */
private fun formatPackageSize(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return String.format(java.util.Locale.US, "%.1fMB", megabytes)
}
