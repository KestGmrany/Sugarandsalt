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

package westgerani.kestgmrany.sugarandsalt.ui.pages.home

import android.content.ContentValues
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.pow
import kotlin.math.sin
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbarDefaults
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassSecondaryPopup
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.AiImageGeneration
import top.yukonga.miuix.kmp.icon.symbol.Cutout
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.LocalRedraw
import top.yukonga.miuix.kmp.icon.symbol.MoreCircle
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.icon.symbol.Hd
import top.yukonga.miuix.kmp.icon.symbol.Replace
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.icon.symbol.Redo
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.layout.CascadingPopupDefaults
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.glass.GlassNavigationBar
import westgerani.kestgmrany.sugarandsalt.ui.glass.GlassNavigationBarDefaults
import westgerani.kestgmrany.sugarandsalt.ui.glass.GlassNavigationItem
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.LocalUpdateState
import westgerani.kestgmrany.sugarandsalt.data.ModelStore
import westgerani.kestgmrany.sugarandsalt.data.UpscalePackage
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalerFactory
import westgerani.kestgmrany.sugarandsalt.upscale.toUpscaleConfig
import westgerani.kestgmrany.sugarandsalt.ui.utils.GlassTipIconButton
import westgerani.kestgmrany.sugarandsalt.ui.utils.ToggleTopBarButtonSlot
import westgerani.kestgmrany.sugarandsalt.ui.utils.PngEncoder
import westgerani.kestgmrany.sugarandsalt.ui.utils.TooltipIconButton
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayer
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
import westgerani.kestgmrany.sugarandsalt.ui.utils.resolveImageTitle
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.segment.SegmentOverlay
import westgerani.kestgmrany.sugarandsalt.diagnostics.DiagLog
import westgerani.kestgmrany.sugarandsalt.ui.segment.SegmentProcessingOverlay

private val ToolbarBottomInset = 56.dp
private const val MorphDurationMillis = 320
private const val ToolbarShiftMillis = 220
private const val ImageFadeMillis = 180
private const val ImageMorphMillis = 220
private const val CutoutFlightMillis = 320
private const val EditLandMillis = 200
private const val ProcessingExitMillis = 120
private const val ProcessingEnterMillis = 260
private const val MattingDimEnterMillis = 360
private const val MattingDimHoldMillis = 120L
private const val MattingBrightUpMillis = 240
private const val MattingBrightDownMillis = 320
private const val MattingBrightGain = 0.15f
private const val MattingCropAlphaThreshold = 8
private val CardVerticalGap = 12.dp

private enum class PendingDialog { Delete, Save }

private enum class ToolbarAction { Add, Play, Pause, Undo }

private data class OutputFormat(
    val label: String,
    val mimeType: String,
    val extension: String,
    val compressFormat: Bitmap.CompressFormat,
)

private val QualityOptions = listOf(90, 95, 100)

private val OutputFormats = listOf(
    OutputFormat("PNG", "image/png", "png", Bitmap.CompressFormat.PNG),
    OutputFormat("JPEG", "image/jpeg", "jpg", Bitmap.CompressFormat.JPEG),
    OutputFormat("WebP", "image/webp", "webp", Bitmap.CompressFormat.WEBP_LOSSY),
)


@Composable
fun HomePage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val navigator = LocalNavigator.current
    val navScope = LocalNavTransitionScope.current
    val imageState = LocalHomeImageState.current
    val appState = LocalState.current
    val updateAppState = LocalUpdateState.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }

    var models by remember { mutableStateOf<List<UpscalePackage>>(emptyList()) }
    var modelsLoaded by remember { mutableStateOf(false) }
    var modelsRefresh by remember { mutableIntStateOf(0) }
    var selectedModel by remember { mutableIntStateOf(0) }
    var selectedVariant by remember { mutableIntStateOf(0) }

    LaunchedEffect(modelsRefresh, ModelStore.revision) {
        val keepId = models.getOrNull(selectedModel)?.models?.getOrNull(selectedVariant)?.id
        val loaded = withContext(Dispatchers.IO) {
            ModelStore.listPackages(context) to ModelStore.selectedId(context)
        }
        models = loaded.first
        modelsLoaded = true
        // The model page switch writes the chosen id to the prefs, so the stored id wins over
        // the one this page was showing; keepId only covers a stored id that is no longer
        // installed (e.g. the package was just deleted).
        val storedId = loaded.second
        val storedIndex = if (storedId != null) {
            models.indexOfFirst { modelPackage -> modelPackage.models.any { it.id == storedId } }
        } else {
            -1
        }
        val targetId = if (storedIndex >= 0) storedId else keepId ?: storedId
        if (targetId != null) {
            val packageIndex = models.indexOfFirst { modelPackage ->
                modelPackage.models.any { it.id == targetId }
            }
            if (packageIndex >= 0) {
                val variantIndex = models[packageIndex].models.indexOfFirst { it.id == targetId }
                selectedModel = packageIndex
                if (variantIndex >= 0) selectedVariant = variantIndex
            }
        }
    }
    LaunchedEffect(models) {
        if (selectedModel > models.lastIndex) selectedModel = 0
        val lastVariant = models.getOrNull(selectedModel)?.models?.lastIndex ?: 0
        if (selectedVariant > lastVariant) selectedVariant = 0
    }
    val selectedModelId = models.getOrNull(selectedModel)?.models?.getOrNull(selectedVariant)?.id
    // Publishing the visible model back to the store is only a fallback for a missing stored id;
    // it must not overwrite a newer choice made on the model page.
    LaunchedEffect(selectedModelId, modelsLoaded) {
        if (!modelsLoaded) return@LaunchedEffect
        val id = selectedModelId ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            if (ModelStore.selectedId(context) == null) ModelStore.setSelectedId(context, id)
        }
    }

    var showModelMenu by remember { mutableStateOf(false) }
    // 0 = run the model, 1 = edit the result. Owned here so the bottom bar can swap with the tab.
    var homeTab by remember { mutableIntStateOf(0) }
    val modelMenuOnTop by remember(navScope) { computedStateOf { navScope.relativeDepth == 0f } }
    LaunchedEffect(modelMenuOnTop) {
        if (modelMenuOnTop && modelsLoaded) modelsRefresh++
    }
    LaunchedEffect(showModelMenu) {
        if (showModelMenu) modelsRefresh++
    }
    val modelMenuAnchor = rememberGlassPopupAnchor()
    var modelMenuPackage by remember { mutableStateOf<UpscalePackage?>(null) }
    var modelMenuOpen by remember { mutableStateOf(false) }
    var modelMenuRowBounds by remember { mutableStateOf(Rect.Zero) }
    var modelMenuWidth by remember { mutableStateOf(0.dp) }
    val modelMenuDensity = LocalDensity.current
    val modelMenuArrowTurn = CascadingPopupDefaults.arrowRotation(LocalLayoutDirection.current)
    val modelMenuArrow = animateFloatAsState(
        targetValue = if (modelMenuOpen) modelMenuArrowTurn else 0f,
        animationSpec = CascadingPopupDefaults.arrowSpring(modelMenuOpen),
    )
    val modelMenuPrimaryBackdrop = rememberLayerBackdrop()
    var showTunePopup by remember { mutableStateOf(false) }
    val tunePopupAnchor = rememberGlassPopupAnchor()

    // More menu: models and settings entries.
    var showMoreMenu by remember { mutableStateOf(false) }
    val moreMenuAnchor = rememberGlassPopupAnchor()
    var pendingRoute by remember { mutableStateOf<Route?>(null) }
    val modelsLabel = stringResource(R.string.models_title)
    val settingsLabel = stringResource(R.string.settings_title)
    val moreEntries = remember(modelsLabel, settingsLabel) {
        listOf(
            DropdownEntry(
                items = listOf(
                    DropdownItem(
                        text = modelsLabel,
                        selected = false,
                        onClick = {
                            showMoreMenu = false
                            pendingRoute = Route.Models
                        },
                    ),
                    DropdownItem(
                        text = settingsLabel,
                        selected = false,
                        onClick = {
                            showMoreMenu = false
                            pendingRoute = Route.Settings
                        },
                    ),
                ),
            ),
        )
    }
    LaunchedEffect(pendingRoute, showMoreMenu) {
        val route = pendingRoute ?: return@LaunchedEffect
        if (!showMoreMenu) {
            delay(220)
            navigator.push(route)
            pendingRoute = null
        }
    }

    val mattingModel = models.getOrNull(selectedModel)?.models?.getOrNull(selectedVariant)?.isMatting == true
    val selectedFormat = OutputFormats.getOrNull(appState.outputFormat) ?: OutputFormats.first()
    val sourceFormat = if (appState.followSourceFormat) {
        // Without a picked image the mime type is unknown; fall back to the chosen format so
        // the quality option does not look disabled just because PNG happened to be first.
        OutputFormats.firstOrNull { it.mimeType == imageState.mimeType } ?: selectedFormat
    } else {
        selectedFormat
    }
    val effectiveFormat = if (mattingModel) OutputFormats.first() else sourceFormat
    // While following the source format the real format is unknown until an image is picked,
    // so keep the quality option usable instead of treating the fallback as lossless PNG.
    val formatKnown = !appState.followSourceFormat || imageState.mimeType != null
    val qualityEnabled = effectiveFormat.compressFormat != Bitmap.CompressFormat.PNG || !formatKnown
    fun taskIcon(modelPackage: UpscalePackage): ImageVector =
        if (modelPackage.manifest.task.equals("matting", ignoreCase = true)) {
            MiuixIcons.Symbol.Cutout.toImageVector()
        } else {
            MiuixIcons.Symbol.AiImageGeneration.toImageVector()
        }
    val modelMenuSecondaryBackdrop = remember(backdrop, modelMenuPrimaryBackdrop) {
        backdrop?.let { scene ->
            object : Backdrop {
                override val isCoordinatesDependent = true
                override val offsetResidualX: Float get() = scene.offsetResidualX
                override val offsetResidualY: Float get() = scene.offsetResidualY

                override fun DrawScope.drawBackdrop(
                    density: Density,
                    coordinates: LayoutCoordinates?,
                    layerBlock: (GraphicsLayerScope.() -> Unit)?,
                    downscaleFactor: Float,
                ) {
                    with(scene) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
                    with(modelMenuPrimaryBackdrop) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
                }
            }
        }
    }
    val outputQualityLabel = stringResource(R.string.home_output_quality)
    val outputFormatLabel = stringResource(R.string.home_output_format)
    val followSourceLabel = stringResource(R.string.home_follow_source)
    val tuneEntries = remember(
        appState.outputFormat,
        appState.outputQuality,
        appState.followSourceFormat,
        effectiveFormat,
        mattingModel,
        outputQualityLabel,
        outputFormatLabel,
        followSourceLabel,
    ) {
        listOf(
            DropdownEntry(
                items = listOf(
                    DropdownItem(
                        text = outputQualityLabel,
                        selected = false,
                        enabled = qualityEnabled,
                        children = QualityOptions.map { quality ->
                            DropdownItem(
                                text = quality.toString(),
                                selected = appState.outputQuality == quality,
                                enabled = qualityEnabled,
                                onClick = {
                                    updateAppState { state -> state.copy(outputQuality = quality) }
                                },
                            )
                        },
                    ),
                    DropdownItem(
                        text = outputFormatLabel,
                        selected = false,
                        enabled = !appState.followSourceFormat && !mattingModel,
                        children = OutputFormats.mapIndexed { index, format ->
                            DropdownItem(
                                text = format.label,
                                selected = if (mattingModel) {
                                    format.compressFormat == Bitmap.CompressFormat.PNG
                                } else {
                                    appState.outputFormat == index
                                },
                                enabled = !appState.followSourceFormat && !mattingModel,
                                onClick = {
                                    updateAppState { state -> state.copy(outputFormat = index) }
                                },
                            )
                        },
                    ),
                ),
            ),
            DropdownEntry(
                items = listOf(
                    DropdownItem(
                        text = followSourceLabel,
                        selected = appState.followSourceFormat,
                        enabled = !mattingModel,
                        onClick = {
                            updateAppState { state -> state.copy(followSourceFormat = !state.followSourceFormat) }
                        },
                    ),
                ),
            ),
        )
    }

    val scope = rememberCoroutineScope()
    var pickToken by remember { mutableIntStateOf(0) }
    var imageTitle by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var processingSwap by remember { mutableStateOf(false) }
    var processingAlive by remember { mutableStateOf(false) }
    var processingSession by remember { mutableIntStateOf(0) }
    val processingPresence = remember { Animatable(0f) }
    val mattingDim = remember { Animatable(0f) }
    val mattingBright = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        mattingDim.snapTo(if (imageState.mattingBase != null) 1f else 0f)
    }
    LaunchedEffect(processingSession, running, processingAlive) {
        if (running || processingAlive) {
            processingPresence.animateTo(1f, tween(ProcessingEnterMillis, easing = LinearEasing))
        } else {
            processingPresence.animateTo(0f, tween(ProcessingExitMillis, easing = LinearEasing))
        }
    }
    var runToken by remember { mutableIntStateOf(0) }
    var activeRun by remember { mutableStateOf<Job?>(null) }
    var segmentSource by remember { mutableStateOf<Bitmap?>(null) }
    var segmentResult by remember { mutableStateOf<Bitmap?>(null) }
    var segmentRunning by remember { mutableStateOf(false) }
    var segmentClosing by remember { mutableStateOf(false) }

    LaunchedEffect(imageState.uri, pickToken) {
        segmentSource = null
        segmentResult = null
        segmentRunning = false
        segmentClosing = false
        processingAlive = false
        processingSwap = false
        running = false
        activeRun?.cancel()
        activeRun = null
    }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveToken by remember { mutableIntStateOf(0) }
    var toolbarVisible by remember { mutableStateOf(true) }
    var pendingDialog by remember { mutableStateOf<PendingDialog?>(null) }

    LaunchedEffect(pendingDialog) {
        val target = pendingDialog ?: return@LaunchedEffect
        delay(ToolbarShiftMillis.toLong())
        when (target) {
            PendingDialog.Delete -> showDeleteDialog = true
            PendingDialog.Save -> showSaveDialog = true
        }
        pendingDialog = null
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            imageState.revealed = false
            imageState.processed = false
            imageState.decodedUri = null
            imageState.uri = uri
            pickToken += 1
        }
    }

    LaunchedEffect(imageState.uri, pickToken) {
        val uri = imageState.uri
        if (uri == null) {
            imageState.bitmap = null
            imageState.decodedUri = null
            imageState.mimeType = null
            imageTitle = null
            return@LaunchedEffect
        }
        imageTitle = resolveImageTitle(context, uri)
        if (imageState.decodedUri == uri) return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }
        imageState.originalBytes = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
                    fd.length.takeIf { it > 0 }
                }
            }.getOrNull()
        }
        imageState.mimeType = withContext(Dispatchers.IO) { context.contentResolver.getType(uri) }
        imageState.decodedUri = uri
        imageState.bitmap = decoded
    }

    LaunchedEffect(pickToken, imageState.bitmap) {
        if (imageState.bitmap != null) {
            delay(MorphDurationMillis.toLong())
            imageState.revealed = true
        }
    }

    LaunchedEffect(runToken) {
        if (runToken == 0) return@LaunchedEffect
        val source = imageState.bitmap ?: return@LaunchedEffect
        val model = models.getOrNull(selectedModel)?.models?.getOrNull(selectedVariant) ?: return@LaunchedEffect
        processingAlive = true
        processingSession += 1
        running = true
        processingSwap = false
        imageState.mattingBase = null
        mattingDim.snapTo(0f)
        mattingBright.snapTo(0f)
        // Run the model on the component scope: a recomposition or an explicit stop must not
        // cancel the work half way, only the stop button may interrupt it.
        var output: Bitmap? = null
        var failure: String? = null
        val job = scope.launch(Dispatchers.IO) {
            try {
                val upscaler = UpscalerFactory.create(
                    model = model,
                    onnxConfig = appState.toUpscaleConfig(),
                    workDir = context.cacheDir,
                )
                output = upscaler.use { it.upscale(source) }
            } catch (cancel: CancellationException) {
                // A stop cancels the job: do not publish the result of an aborted run.
                throw cancel
            } catch (error: Throwable) {
                failure = "${error::class.java.simpleName}: ${error.message}"
            }
        }
        activeRun = job
        // Poll instead of letting the effect own the job, otherwise a composition change cancels it.
        while (job.isActive) {
            delay(16)
        }
        activeRun = null
        failure?.let { DiagLog.event("upscale", "failed: $it") }
        if (job.isCancelled) return@LaunchedEffect
        if (output != null) {
            // Auto crop applies to the result itself, not only to the saved file, so the toggle
            // has a visible effect. Trim the transparent border once, right when the cutout lands.
            val produced = output!!
            val cropped = if (model.isMatting && appState.mattingAutoCrop) {
                withContext(Dispatchers.Default) { cropAlphaBounds(produced) }
            } else {
                produced
            }
            processingSwap = true
            imageState.mattingBase = if (model.isMatting) source else null
            imageState.bitmap = cropped
            imageState.revealed = true
            imageState.processed = true
        } else {
            // A failed run has no result to reveal, so nothing else clears the indicator: drop it
            // here or the particles keep playing after the button returns to the start state.
            processingSwap = false
            processingAlive = false
        }
        running = false
    }

    // The release indicator stays on while the cutout reveal plays so the overlay does not flash off
    // between the particle fade out and the subject reveal. Wait for the indicator to reach full
    // strength with snapshotFlow instead of keying this effect on the animated value: keying it on
    // the value restarts the effect on every frame and the tail below never runs.
    LaunchedEffect(processingSwap, processingAlive) {
        if (!processingSwap || !processingAlive) return@LaunchedEffect
        if (processingPresence.value < 1f) {
            snapshotFlow { processingPresence.value }.first { it >= 1f }
        }
        // Let the particles fade with the same fade out length as the cutout overlay before the
        // subject reveal starts, otherwise both animations overlap and the result flashes.
        delay(ProcessingExitMillis.toLong())
        if (imageState.mattingBase != null) {
            mattingDim.animateTo(1f, tween(MattingDimEnterMillis, easing = LinearEasing))
            delay(MattingDimHoldMillis)
            mattingBright.animateTo(1f, tween(MattingBrightUpMillis, easing = LinearEasing))
            mattingBright.animateTo(0f, tween(MattingBrightDownMillis, easing = LinearEasing))
        }
        // These two are keys of this effect, so they must be written last: writing them earlier
        // cancels the effect and the tail below would never run.
        processingSwap = false
        processingAlive = false
    }

    LaunchedEffect(saveToken) {
        if (saveToken == 0) return@LaunchedEffect
        val ready = segmentResult
        val source = imageState.bitmap
        if (ready == null && source == null) return@LaunchedEffect
        val format = effectiveFormat
        // The cutout path already cropped the result when it landed, so save as is here.
        val bitmap = ready ?: source!!
        val saved = withContext(Dispatchers.IO) {
            runCatching { saveBitmapToGallery(context, bitmap, format, appState.outputQuality) }.getOrDefault(false)
        }
        Toast.makeText(
            context,
            resources.getString(if (saved) R.string.home_saved else R.string.home_save_failed),
            Toast.LENGTH_SHORT,
        ).show()
    }

    val sceneBitmap = imageState.bitmap
    val sceneSource = imageState.decodedUri?.toString()
    var shownBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var shownSource by remember { mutableStateOf<String?>(null) }
    // Cutout edit view: once a cutout result is ready, the "edit" tab hides the photo behind it and
    // shows the isolated subject on a plain surface instead.
    val editingCutout = homeTab == 1 && segmentResult != null
    // Encode the result in the background the moment it exists, so the details tab can show the
    // real byte size right away. Cached on the image state for later visits.
    val detailsResult = segmentResult ?: imageState.bitmap.takeIf { imageState.processed }
    val resultBytesKey = detailsResult?.let {
        "${System.identityHashCode(it)}-${effectiveFormat.label}-${appState.outputQuality}"
    }
    LaunchedEffect(resultBytesKey) {
        val bitmap = detailsResult ?: return@LaunchedEffect
        if (resultBytesKey == null || imageState.resultBytesKey == resultBytesKey) return@LaunchedEffect
        val size = withContext(Dispatchers.IO) {
            runCatching {
                if (effectiveFormat.compressFormat == Bitmap.CompressFormat.PNG) {
                    // PngEncoder at level 1 is ~3x faster than Bitmap.compress and the number
                    // still matches what saveBitmapToGallery writes (it uses the same encoder).
                    PngEncoder.byteCount(bitmap)
                } else {
                    val out = ByteArrayOutputStream()
                    bitmap.compress(effectiveFormat.compressFormat, appState.outputQuality, out)
                    out.size().toLong().takeIf { it > 0 }
                }
            }.getOrNull()
        }
        imageState.resultBytes = size
        imageState.resultBytesKey = resultBytesKey
    }
    // Upscaler tabs are pages of a HorizontalPager, like the Miuix example app: swiping and the
    // tab bar stay in sync. The matting model keeps its own cutout editor view instead.
    val detailsPagerState = rememberPagerState(pageCount = { 2 })
    LaunchedEffect(homeTab) {
        if (!mattingModel && detailsPagerState.currentPage != homeTab) {
            detailsPagerState.animateScrollToPage(homeTab)
        }
    }
    LaunchedEffect(detailsPagerState) {
        if (mattingModel) return@LaunchedEffect
        snapshotFlow { detailsPagerState.currentPage }.collect { page ->
            if (homeTab != page) homeTab = page
        }
    }
    val editFade = remember { Animatable(0f) }
    val editLanded = remember { Animatable(0f) }
    // cutoutFlight is a separate progress from editFade: editFade also fades the photo behind the
    // cutout, so driving the flight with it let the photo fade while the subject was still
    // landing and both frames showed two subjects at once.
    val cutoutFlight = remember { Animatable(0f) }
    // editSubject keeps a copy of the cutout bitmap: the edit tab clears segmentResult when it
    // opens, so the return flight needs its own reference or the subject pops away at once. It
    // is only used while the return flight is running, otherwise a stale copy would sit on top
    // of the photo and read as a second subject.
    var editSubject by remember { mutableStateOf<Bitmap?>(null) }
    val cutoutSubject = segmentResult ?: editSubject?.takeIf { cutoutFlight.value > 0.001f }
    LaunchedEffect(segmentResult, editingCutout) {
        val result = segmentResult
        if (result != null) editSubject = result
        if (editingCutout) {
            cutoutFlight.snapTo(0f)
            cutoutFlight.animateTo(1f, tween(CutoutFlightMillis, easing = FastOutSlowInEasing))
        } else if (cutoutFlight.value > 0f) {
            cutoutFlight.animateTo(0f, tween(CutoutFlightMillis, easing = FastOutSlowInEasing))
        }
    }
    // Once the return flight is over, forget the copy so the next photo never flashes the old
    // subject.
    LaunchedEffect(cutoutFlight.value, editingCutout) {
        if (!editingCutout && cutoutFlight.value <= 0.001f && segmentResult == null) {
            editSubject = null
        }
    }
    LaunchedEffect(editingCutout) {
        if (editingCutout) {
            editLanded.snapTo(0f)
            // The photo fades out with the same tween as the flight, so it is gone exactly when
            // the subject reaches the edit view.
            editFade.animateTo(1f, tween(CutoutFlightMillis, easing = FastOutSlowInEasing))
            // The subject has landed: only now fade in the plain surface behind it.
            editLanded.animateTo(1f, tween(EditLandMillis))
        } else {
            editLanded.animateTo(0f, tween(EditLandMillis))
            editFade.animateTo(0f, tween(CutoutFlightMillis, easing = FastOutSlowInEasing))
        }
    }
    val segmentModel = remember(models, selectedModel, selectedVariant) {
        models.getOrNull(selectedModel)?.models?.getOrNull(selectedVariant)?.takeIf { it.isMatting }
            ?: models.asSequence().flatMap { it.models.asSequence() }.firstOrNull { it.isMatting }
    }
    val sceneAlpha = remember { Animatable(0f) }
    val sceneRatio = remember { Animatable(1f) }
    val scenePlaceholder = remember { Animatable(0f) }
    // Bounds of the displayed photo box, in window space, so the cutout result can fly from
    // its place in the photo over to the edit view instead of popping there.
    var sceneBox by remember { mutableStateOf(Rect.Zero) }

    var undoRequest by remember { mutableIntStateOf(0) }
    var undoSwap by remember { mutableStateOf(false) }
    var undoOverlay by remember { mutableStateOf<Bitmap?>(null) }
    val undoAlpha = remember { Animatable(0f) }
    LaunchedEffect(undoRequest) {
        if (undoRequest == 0) return@LaunchedEffect
        segmentResult = null
        segmentSource = null
        val original = imageState.originalBitmap ?: shownBitmap ?: return@LaunchedEffect
        if (mattingDim.value > 0.001f) {
            mattingDim.animateTo(0f, tween(MattingDimEnterMillis, easing = LinearEasing))
        }
        mattingBright.snapTo(0f)
        undoAlpha.snapTo(1f)
        undoOverlay = shownBitmap
        undoSwap = true
        imageState.bitmap = original
        imageState.revealed = false
        imageState.processed = false
        undoAlpha.animateTo(0f, tween(ImageMorphMillis, easing = LinearEasing))
        undoOverlay = null
        imageState.mattingBase = null
    }
    var shownPick by remember { mutableIntStateOf(0) }
    LaunchedEffect(sceneBitmap, sceneSource, pickToken) {
        val target = sceneBitmap
        val shown = shownBitmap
        if (target == null) {
            if (shown != null) {
                sceneAlpha.animateTo(0f, tween(ImageFadeMillis))
            }
            shownBitmap = null
            shownSource = null
            imageState.originalBitmap = null
            imageState.mattingBase = null
            mattingDim.snapTo(0f)
            mattingBright.snapTo(0f)
            shownPick = pickToken
            return@LaunchedEffect
        }
        val ratio = target.width.toFloat() / target.height
        if (undoSwap) {
            undoSwap = false
            shownBitmap = target
            shownSource = sceneSource
            sceneRatio.snapTo(ratio)
            scenePlaceholder.snapTo(0f)
            sceneAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        if (processingSwap) {
            // Do not clear processingSwap here: the effect that owns it also clears processingAlive
            // and it has to run, otherwise the particles keep playing after the result lands.
            shownBitmap = target
            shownSource = sceneSource
            shownPick = pickToken
            sceneRatio.snapTo(ratio)
            scenePlaceholder.snapTo(0f)
            sceneAlpha.snapTo(1f)
            mattingBright.snapTo(0f)
            mattingDim.snapTo(0f)
            return@LaunchedEffect
        }
        if (shown == null) {
            shownBitmap = target
            shownSource = sceneSource
            shownPick = pickToken
            if (imageState.originalBitmap == null) {
                imageState.originalBitmap = target
            }
            sceneRatio.snapTo(ratio)
            if (pickToken == 0) {
                // Entered from the processing list with an already decoded bitmap: show it at once.
                sceneAlpha.snapTo(1f)
            } else {
                sceneAlpha.snapTo(0f)
                sceneAlpha.animateTo(1f, tween(ImageFadeMillis))
            }
            return@LaunchedEffect
        }
        if (pickToken != shownPick && imageState.decodedUri == null) {
            return@LaunchedEffect
        }
        val repick = pickToken != shownPick
        if (!repick && sceneSource != shownSource) {
            // Switched from the processing list with an already decoded bitmap: show it at once
            // instead of morphing the aspect ratio, so the image never flashes the previous one.
            imageState.mattingBase = null
            mattingDim.snapTo(0f)
            mattingBright.snapTo(0f)
            shownBitmap = target
            shownSource = sceneSource
            shownPick = pickToken
            imageState.originalBitmap = target
            sceneRatio.snapTo(ratio)
            sceneAlpha.snapTo(1f)
            scenePlaceholder.snapTo(0f)
            return@LaunchedEffect
        }
        sceneAlpha.animateTo(0f, tween(ImageFadeMillis))
        if (repick || sceneSource != shownSource) {
            imageState.mattingBase = null
            mattingDim.snapTo(0f)
            mattingBright.snapTo(0f)
            scenePlaceholder.animateTo(1f, tween(ImageFadeMillis))
            shownBitmap = target
            shownSource = sceneSource
            shownPick = pickToken
            imageState.originalBitmap = target
            sceneRatio.animateTo(ratio, tween(ImageMorphMillis))
            sceneAlpha.animateTo(1f, tween(ImageFadeMillis))
            scenePlaceholder.animateTo(0f, tween(ImageFadeMillis))
        } else {
            shownBitmap = target
            sceneRatio.animateTo(ratio, tween(ImageMorphMillis))
            sceneAlpha.animateTo(1f, tween(ImageFadeMillis))
        }
    }
    val hasImage = imageState.uri != null
    val hasModel = models.getOrNull(selectedModel)?.models?.getOrNull(selectedVariant) != null
    val canRun = !hasImage || running || segmentRunning || hasModel
    val canSave = hasImage && !running && !segmentRunning && (imageState.processed || segmentResult != null)
    // Hold the screen on while a model is running so a long inference never dims mid-work.
    val keepScreenOn = running || segmentRunning
    val activity = context.findActivity()
    DisposableEffect(activity, keepScreenOn) {
        if (activity == null) return@DisposableEffect onDispose {}
        val window = activity.window
        val previous = window.attributes.flags
        if (keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn || previous and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0) {
                if (previous and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON == 0) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            HomeTopBar(
                backdrop = backdrop,
                tunePopupAnchor = tunePopupAnchor,
                moreMenuAnchor = moreMenuAnchor,
                mattingModel = mattingModel,
                selectedTab = homeTab,
                onSelectTab = { homeTab = it },
                canRemove = imageState.uri != null,
                ready = modelsLoaded,
                onRemove = {
                    pendingDialog = PendingDialog.Delete
                    toolbarVisible = false
                },
                processed = (imageState.processed || segmentResult != null) && !running,
                onSave = {
                    pendingDialog = PendingDialog.Save
                    toolbarVisible = false
                },
                onUndo = {
                    if (segmentResult != null && !running && !segmentRunning) {
                        segmentResult = null
                        if (segmentSource != null) {
                            segmentClosing = true
                        } else {
                            undoRequest += 1
                        }
                    } else {
                        undoRequest += 1
                    }
                },
                onTune = { if (!mattingModel) showTunePopup = !showTunePopup },
                onMore = { showMoreMenu = !showMoreMenu },
            )
        },
    ) { innerPadding ->
        val outsideBottom = GlassFloatingToolbarDefaults.OutSidePadding.calculateBottomPadding()
        val contentPadding = pageContentPadding(
            innerPadding = innerPadding,
            outerPadding = padding,
            extraBottom = 24.dp + outsideBottom + ToolbarBottomInset + CardVerticalGap,
        )
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                val photoPage: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                            .clipToBounds(),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedVisibility(
                            visible = shownBitmap == null,
                            enter = fadeIn(tween(ImageFadeMillis)),
                            exit = fadeOut(tween(ImageFadeMillis)),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Photos.toImageVector(),
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(96.dp),
                                )
                                Text(
                                    text = stringResource(R.string.home_no_image),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                        shownBitmap?.let { bitmap ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(sceneRatio.value)
                                    .onGloballyPositioned { coordinates ->
                                        sceneBox = coordinates.boundsInWindow()
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MiuixTheme.colorScheme.surfaceContainer)
                                        .graphicsLayer { alpha = scenePlaceholder.value },
                                )
                                // The plain edit surface is only revealed when the cutout has
                                // landed on the edit tab, so the subject never floats over a
                                // surface that was already there.
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MiuixTheme.colorScheme.surfaceContainer)
                                        .graphicsLayer { alpha = if (editLanded.value >= 1f) 1f else 0f },
                                )
                                imageState.mattingBase?.let { base ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { alpha = 1f - editFade.value },
                                    ) {
                                        Image(
                                            bitmap = base.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { clip = true },
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { alpha = mattingDim.value }
                                                .background(Color.Black.copy(alpha = 0.6f)),
                                        )
                                    }
                                }
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    colorFilter = if (mattingBright.value > 0.001f) {
                                        val scale = 1f + MattingBrightGain * mattingBright.value
                                        ColorFilter.colorMatrix(
                                            ColorMatrix().apply { setToScale(scale, scale, scale, 1f) },
                                        )
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = sceneAlpha.value * (1f - editFade.value)
                                            clip = true
                                        },
                                )
                                cutoutSubject?.let { subject ->
                                    // The cutout result flies between the two tabs: the frame is a Rect
                                    // interpolated between where the subject sits in the photo and the
                                    // centred edit view, so the change of tab reads as a move and a
                                    // scale instead of a cut. The offset/scale is applied in the image
                                    // element size space, which is what graphicsLayer sizes.
                                    val from = subjectFrame(bitmap, subject, sceneBox.size, sceneBox)
                                    val to = fitFrame(subject, sceneBox)
                                    val target = lerp(from, to, cutoutFlight.value)
                                    val relative = target.translate(-sceneBox.left, -sceneBox.top)
                                    Image(
                                        bitmap = subject.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                alpha = if (cutoutFlight.value <= 0.001f) 0f else 1f
                                                clip = true
                                                translationX = relative.center.x - size.width / 2f
                                                translationY = relative.center.y - size.height / 2f
                                                scaleX = relative.width / size.width.toFloat()
                                                scaleY = relative.height / size.height.toFloat()
                                            },
                                    )
                                }
                                undoOverlay?.let { overlay ->
                                    Image(
                                        bitmap = overlay.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                alpha = undoAlpha.value
                                                clip = true
                                            },
                                    )
                                }
                                SegmentProcessingOverlay(
                                    active = running || processingPresence.value > 0.001f,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                segmentSource?.let { source ->
                                    SegmentOverlay(
                                        source = source,
                                        model = segmentModel,
                                        config = appState.toUpscaleConfig(),
                                        closing = segmentClosing,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { alpha = 1f - editFade.value },
                                        onResult = { result ->
                                            // Auto crop must also reach the cutout editor, which keeps
                                            // the subject in segmentResult rather than imageState. Run the
                                            // trim off the main thread so the reveal is not stalled.
                                            scope.launch {
                                                segmentResult = if (appState.mattingAutoCrop) {
                                                    withContext(Dispatchers.Default) { cropAlphaBounds(result) }
                                                } else {
                                                    result
                                                }
                                                segmentRunning = false
                                            }
                                        },
                                        onClosed = {
                                            segmentSource = null
                                            segmentClosing = false
                                            segmentRunning = false
                                        },
                                        onDismiss = {
                                            segmentRunning = false
                                            segmentClosing = false
                                            segmentSource = null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                if (mattingModel) {
                    photoPage()
                } else {
                    HorizontalPager(
                        state = detailsPagerState,
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.Top,
                    ) { page ->
                        if (page == 0) {
                            photoPage()
                        } else {
                            HomeDetailsPanel(
                                backdrop = backdrop,
                                original = imageState.originalBitmap,
                                originalBytes = imageState.originalBytes,
                                result = segmentResult ?: imageState.bitmap.takeIf { imageState.processed },
                                mimeType = imageState.mimeType,
                                outputFormat = effectiveFormat,
                                outputQuality = appState.outputQuality,
                                modifier = Modifier.padding(contentPadding),
                            )
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = toolbarVisible && homeTab == 0,
                enter = slideInVertically(animationSpec = tween(ToolbarShiftMillis)) { it } +
                    fadeIn(tween(ToolbarShiftMillis)),
                exit = slideOutVertically(animationSpec = tween(ToolbarShiftMillis)) { it } +
                    fadeOut(tween(ToolbarShiftMillis)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Row(
                    modifier = Modifier.padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassFloatingToolbar(
                        backdrop = backdrop,
                        cornerRadius = 24.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TooltipIconButton(
                                tooltip = stringResource(R.string.home_replace_image),
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                enabled = imageState.uri != null && !running,
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Replace.toImageVector(),
                                    contentDescription = stringResource(R.string.home_replace_image),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .alpha(if (imageState.uri != null && !running) 1f else 0.38f),
                                )
                            }
                            TooltipIconButton(
                                tooltip = when {
                                    imageState.uri == null -> stringResource(R.string.home_add_image)
                                    running || segmentRunning -> stringResource(R.string.home_stop_processing)
                                    mattingModel -> stringResource(R.string.home_cutout)
                                    imageState.processed -> stringResource(R.string.home_start)
                                    else -> stringResource(R.string.home_start)
                                },
                                onClick = {
                                    when {
                                        imageState.uri == null -> mediaPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                        running || segmentRunning -> {
                                            runToken = 0
                                            running = false
                                            segmentRunning = false
                                            processingAlive = false
                                            processingSwap = false
                                            activeRun?.cancel()
                                            activeRun = null
                                            // Drop the cutout overlay at once: leaving it composed keeps
                                            // the inference effect alive, so the result would still
                                            // arrive after the stop and overwrite the image.
                                            segmentResult = null
                                            segmentClosing = false
                                            segmentSource = null
                                        }
                                        mattingModel -> {
                                            segmentResult = null
                                            segmentClosing = false
                                            segmentRunning = true
                                            segmentSource = shownBitmap
                                        }
                                        else -> runToken += 1
                                    }
                                },
                                enabled = canRun,
                            ) {
                                Box(
                                    modifier = Modifier.size(28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedContent(
                                        targetState = when {
                                            imageState.uri == null -> ToolbarAction.Add
                                            running || segmentRunning -> ToolbarAction.Pause
                                            else -> ToolbarAction.Play
                                        },
                                        transitionSpec = {
                                            (
                                                fadeIn(tween(220)) +
                                                    scaleIn(initialScale = 0.7f, animationSpec = tween(220))
                                                ) togetherWith (
                                                fadeOut(tween(140)) +
                                                    scaleOut(targetScale = 0.7f, animationSpec = tween(140))
                                                )
                                        },
                                        contentAlignment = Alignment.Center,
                                    ) { action ->
                                        Icon(
                                            imageVector = when (action) {
                                                ToolbarAction.Add -> MiuixIcons.Symbol.Add.toImageVector()
                                                ToolbarAction.Play -> MiuixIcons.Symbol.Play.toImageVector()
                                                ToolbarAction.Pause -> MiuixIcons.Symbol.Pause.toImageVector()
                                                ToolbarAction.Undo -> MiuixIcons.Symbol.Undo.toImageVector()
                                            },
                                            contentDescription = when (action) {
                                                ToolbarAction.Add -> stringResource(R.string.home_upload_image)
                                                ToolbarAction.Play -> stringResource(R.string.home_run)
                                                ToolbarAction.Pause -> stringResource(R.string.home_stop_running)
                                                ToolbarAction.Undo -> stringResource(R.string.home_undo)
                                            },
                                            tint = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .alpha(if (canRun) 1f else 0.38f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            TopLayer {
                GlassIconDropdownMenu(
                    show = showTunePopup,
                    onDismissRequest = { showTunePopup = false },
                    anchor = tunePopupAnchor,
                    anchorContent = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Tune.toImageVector(),
                            contentDescription = "Tune",
                            modifier = Modifier.size(28.dp),
                        )
                    },
                    entries = tuneEntries,
                    backdrop = backdrop,
                    collapseOnSelection = false,
                )
                GlassIconDropdownMenu(
                    show = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    anchor = moreMenuAnchor,
                    anchorContent = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.More.toImageVector(),
                            contentDescription = "More",
                            modifier = Modifier.size(28.dp),
                        )
                    },
                    entries = moreEntries,
                    backdrop = backdrop,
                    collapseOnSelection = true,
                )
                Box(
                    modifier = if (modelMenuPackage != null) {
                        Modifier.matchParentSize().layerBackdrop(modelMenuPrimaryBackdrop)
                    } else {
                        Modifier.matchParentSize()
                    },
                ) {
                    GlassTransformPopup(
                        show = showModelMenu,
                        onDismissRequest = {
                            showModelMenu = false
                            modelMenuOpen = false
                        },
                        simplified = true,
                        anchor = modelMenuAnchor,
                        backdrop = backdrop,
                        anchorContent = {
                            Row(
                                modifier = Modifier.alpha(if (modelsLoaded) 1f else 0f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = imageTitle ?: stringResource(R.string.home_no_image),
                                    style = MiuixTheme.textStyles.title4,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        },
                        onMeasured = { size ->
                            modelMenuWidth = with(modelMenuDensity) { size.width.toDp() }
                        },
                    ) {
                        if (models.isEmpty() && modelsLoaded) {
                            GlassPopupItem(
                                text = stringResource(R.string.home_no_models),
                                onClick = { showModelMenu = false },
                            )
                        } else if (models.isNotEmpty()) {
                            // The popup only switches between the variants of the active package;
                            // picking a different package is done with the enable switch on the
                            // model page.
                            val activePackage = models.getOrNull(selectedModel)
                            activePackage?.models?.forEachIndexed { index, variant ->
                                GlassPopupItem(
                                    text = variant.name,
                                    icon = taskIcon(activePackage),
                                    selected = selectedVariant == index,
                                    onClick = {
                                        selectedVariant = index
                                        showModelMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
                if (modelMenuPackage != null) {
                    GlassSecondaryPopup(
                        show = showModelMenu && modelMenuOpen,
                        onDismissRequest = { modelMenuOpen = false },
                        anchorBounds = modelMenuRowBounds,
                        backdrop = modelMenuSecondaryBackdrop,
                        materialAnchor = modelMenuAnchor,
                        sizing = GlassPopupSizing(minWidth = modelMenuWidth),
                        onDismissFinished = {
                            modelMenuOpen = false
                            modelMenuPackage = null
                        },
                    ) {
                        modelMenuPackage?.let { activePackage ->
                            val activeIndex = models.indexOfFirst { it.id == activePackage.id }
                            GlassPopupItem(
                                text = activePackage.name,
                                icon = taskIcon(activePackage),
                                showArrow = true,
                                arrowRotation = {
                                    modelMenuArrow.value * (1f - modelMenuAnchor.secondaryBackProgress)
                                },
                                onClick = { modelMenuOpen = false },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(
                                    horizontal = GlassPopupDefaults.DividerPaddingHorizontal,
                                    vertical = GlassPopupDefaults.DividerPaddingVertical,
                                ),
                                thickness = GlassPopupDefaults.DividerThickness,
                            )
                            activePackage.models.forEachIndexed { index, variant ->
                                GlassPopupItem(
                                    text = variant.name,
                                    selected = selectedModel == activeIndex && selectedVariant == index,
                                    onClick = {
                                        selectedModel = activeIndex
                                        selectedVariant = index
                                    },
                                )
                            }
                        }
                    }
                }
            }
        GlassDialog(
            show = showDeleteDialog,
            onDismissRequest = { showDeleteDialog = false },
            backdrop = backdrop,
            maxWidth = 340.dp,
            onDismissFinished = { toolbarVisible = true },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.home_delete_image_title),
                    style = MiuixTheme.textStyles.title4,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.home_delete_desc),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassDialogButton(
                        onClick = { showDeleteDialog = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.common_cancel), style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            showDeleteDialog = false
                            imageState.uri = null
                            imageState.bitmap = null
                            imageState.revealed = false
                            imageState.processed = false
                            running = false
                            runToken = 0
                            Toast.makeText(context, resources.getString(R.string.home_deleted), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Destructive,
                    ) {
                        Text(stringResource(R.string.common_delete), style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
        GlassDialog(
            show = showSaveDialog,
            onDismissRequest = { showSaveDialog = false },
            backdrop = backdrop,
            maxWidth = 340.dp,
            onDismissFinished = { toolbarVisible = true },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.home_save_image_title),
                    style = MiuixTheme.textStyles.title4,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.home_save_desc),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassDialogButton(
                        onClick = { showSaveDialog = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.common_cancel), style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            showSaveDialog = false
                            saveToken += 1
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(stringResource(R.string.common_save), style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
        }
    }
}

private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, format: OutputFormat, quality: Int): Boolean {
    val values = ContentValues().apply {
        put(
            MediaStore.Images.Media.DISPLAY_NAME,
            "sugarandsalt_${System.currentTimeMillis()}.${format.extension}",
        )
        put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Sugarandsalt")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    val target = if (format.compressFormat == Bitmap.CompressFormat.PNG || !bitmap.hasAlpha()) {
        bitmap
    } else {
        Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888).also { flattened ->
            Canvas(flattened).apply {
                drawColor(android.graphics.Color.WHITE)
                drawBitmap(bitmap, 0f, 0f, null)
            }
        }
    }
    val stream = context.contentResolver.openOutputStream(uri) ?: return false
    stream.use {
        if (format.compressFormat == Bitmap.CompressFormat.PNG) {
            it.write(PngEncoder.encode(target))
        } else {
            target.compress(format.compressFormat, quality, it)
        }
    }
    return true
}

private fun alphaBounds(bitmap: Bitmap): IntArray? {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    var left = width
    var top = height
    var right = -1
    var bottom = -1
    for (y in 0 until height) {
        val row = y * width
        for (x in 0 until width) {
            if ((pixels[row + x] ushr 24) < MattingCropAlphaThreshold) continue
            if (x < left) left = x
            if (x > right) right = x
            if (y < top) top = y
            if (y > bottom) bottom = y
        }
    }
    if (right < left || bottom < top) return null
    if (left == 0 && top == 0 && right == width - 1 && bottom == height - 1) return null
    return intArrayOf(left, top, right - left + 1, bottom - top + 1)
}

private fun cropAlphaBounds(bitmap: Bitmap): Bitmap {
    val bounds = alphaBounds(bitmap) ?: return bitmap
    return Bitmap.createBitmap(bitmap, bounds[0], bounds[1], bounds[2], bounds[3])
}

/**
 * Where a Fit-scaled photo lands inside the scene box.
 */
private fun photoFrame(bitmap: Bitmap, container: Size, origin: Rect): Rect {
    if (container.width <= 0f || container.height <= 0f) return origin
    val scale = minOf(
        container.width / bitmap.width.toFloat(),
        container.height / bitmap.height.toFloat(),
    )
    val width = bitmap.width * scale
    val height = bitmap.height * scale
    val left = origin.left + (container.width - width) / 2f
    val top = origin.top + (container.height - height) / 2f
    return Rect(left, top, left + width, top + height)
}

/**
 * Where the cutout subject itself sits inside the photo frame: the cropped result keeps the
 * position the subject had in the original photo, so the flight starts from the exact spot the
 * subject occupies in the source image instead of the centre of the photo frame.
 */
private fun subjectFrame(bitmap: Bitmap, subject: Bitmap, container: Size, origin: Rect): Rect {
    val photo = photoFrame(bitmap, container, origin)
    if (photo.width <= 0f || photo.height <= 0f) return photo
    val scaleX = photo.width / bitmap.width.toFloat()
    val scaleY = photo.height / bitmap.height.toFloat()
    val width = subject.width * scaleX
    val height = subject.height * scaleY
    val left = photo.left + (photo.width - width) / 2f
    val top = photo.top + (photo.height - height) / 2f
    return Rect(left, top, left + width, top + height)
}

/**
 * Where the cutout result sits on the edit tab: centered in the photo area, scaled to fit, so
 * the subject keeps its aspect ratio instead of being stretched to the edit frame.
 */
private fun fitFrame(bitmap: Bitmap, container: Rect): Rect {
    if (container.width <= 0f || container.height <= 0f) return container
    val scale = minOf(
        container.width / bitmap.width.toFloat(),
        container.height / bitmap.height.toFloat(),
    )
    val width = bitmap.width * scale
    val height = bitmap.height * scale
    val left = container.left + (container.width - width) / 2f
    val top = container.top + (container.height - height) / 2f
    return Rect(left, top, left + width, top + height)
}

private fun lerpRect(from: Rect, to: Rect, fraction: Float): Rect = lerp(from, to, fraction)

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}


/**
 * Details tab: the facts about the picked photo. Once a run produced a new image the panel
 * switches to a two-column comparison (original vs result) with the resolution and byte sizes.
 */
@Composable
private fun HomeDetailsPanel(
    backdrop: Backdrop?,
    original: Bitmap?,
    originalBytes: Long?,
    result: Bitmap?,
    mimeType: String?,
    outputFormat: OutputFormat,
    outputQuality: Int,
    modifier: Modifier = Modifier,
) {
    val originalFormat = remember(mimeType) {
        mimeType?.substringAfter('/', missingDelimiterValue = "")?.uppercase()?.takeIf { it.isNotEmpty() }
    }
    // The encoded size is computed in HomePage as soon as the result exists.
    val imageState = LocalHomeImageState.current
    val bytesKey = result?.let { "${System.identityHashCode(it)}-${outputFormat.label}-$outputQuality" }
    val resultBytes = if (bytesKey != null && imageState.resultBytesKey == bytesKey) {
        imageState.resultBytes
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailCard(
                modifier = Modifier.weight(1f),
                heading = stringResource(R.string.details_original),
                icon = MiuixIcons.Symbol.Photos.toImageVector(),
                bitmap = original,
                bytes = originalBytes,
                format = originalFormat,
            )
            DetailCard(
                modifier = Modifier.weight(1f),
                heading = stringResource(R.string.details_result),
                icon = MiuixIcons.Symbol.Hd.toImageVector(),
                bitmap = result,
                bytes = resultBytes,
                format = if (result != null) outputFormat.label else null,
            )
        }
    }
}

@Composable
private fun DetailCard(
    heading: String,
    icon: ImageVector,
    bitmap: Bitmap?,
    bytes: Long?,
    format: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = heading,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        if (bitmap == null) {
            Text(
                text = stringResource(R.string.details_none),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            return@Column
        }
        Text(
            text = "${bitmap.width} × ${bitmap.height}",
            style = MiuixTheme.textStyles.title4,
            color = MiuixTheme.colorScheme.onSurface,
        )
        if (format != null) {
            Text(
                text = format,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        if (bytes != null) {
            Text(
                text = formatBytes(bytes),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

private fun formatPixels(pixels: Long): String {
    val mp = pixels / 1_000_000.0
    return if (mp >= 1.0) "%.1f MP".format(mp) else "${pixels} px"
}

private fun formatBytes(bytes: Long): String {
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.0f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}

/**
 * Home title strip: a short GlassNavigationBar with two text-only items (run / edit),
 * plus the existing Tune and More buttons anchored at the top-right like the old app bar.
 */
@Composable
private fun HomeTopBar(
    backdrop: Backdrop?,
    tunePopupAnchor: GlassPopupAnchor,
    moreMenuAnchor: GlassPopupAnchor,
    mattingModel: Boolean,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    canRemove: Boolean,
    ready: Boolean,
    onRemove: () -> Unit,
    processed: Boolean,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onTune: () -> Unit,
    onMore: () -> Unit,
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val runLabel = stringResource(
        if (mattingModel) R.string.home_tab_cutout else R.string.home_tab_upscale,
    )
    val editLabel = stringResource(
        if (mattingModel) R.string.home_tab_edit else R.string.home_tab_details,
    )
    val barItems = remember(runLabel, editLabel) {
        listOf(
            GlassNavigationItem(label = runLabel),
            GlassNavigationItem(label = editLabel),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = statusBarTop)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .alpha(if (ready) 1f else 0f),
    ) {
        GlassNavigationBar(
            items = barItems,
            selectedIndex = selectedTab,
            onSelect = onSelectTab,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.Center),
            defaultWindowInsetsPadding = false,
            height = 40.dp,
            capsuleMaxWidth = 132.dp,
        )
        ToggleTopBarButtonSlot(
            showAlternate = processed,
            alignEnd = false,
            visible = canRemove,
            modifier = Modifier.align(Alignment.CenterStart),
            regular = {
                GlassTipIconButton(
                    onClick = onRemove,
                    tooltip = stringResource(R.string.home_delete_image),
                    size = GlassTopAppBarDefaults.ButtonSize,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Delete.toImageVector(),
                        contentDescription = stringResource(R.string.home_delete_image),
                        modifier = Modifier.size(28.dp),
                    )
                }
            },
            alternate = {
                GlassTipIconButton(
                    onClick = onSave,
                    tooltip = stringResource(R.string.home_save_image),
                    size = GlassTopAppBarDefaults.ButtonSize,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Save.toImageVector(),
                        contentDescription = stringResource(R.string.home_save_image),
                        modifier = Modifier.size(28.dp),
                    )
                }
            },
        )
        ToggleTopBarButtonSlot(
            showAlternate = processed,
            alignEnd = true,
            modifier = Modifier.align(Alignment.CenterEnd),
            regular = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassTipIconButton(
                        onClick = { if (!mattingModel) onTune() },
                        tooltip = stringResource(R.string.home_output_settings),
                        size = GlassTopAppBarDefaults.ButtonSize,
                        modifier = Modifier.glassPopupAnchor(
                            anchor = tunePopupAnchor,
                            cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                            floating = true,
                        ),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Tune.toImageVector(),
                            contentDescription = "Tune",
                            modifier = Modifier
                                .size(28.dp)
                                .alpha(if (mattingModel) 0.38f else 1f)
                                .glassPopupAnchorContent(tunePopupAnchor),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassTipIconButton(
                        onClick = { onMore() },
                        tooltip = stringResource(R.string.common_more),
                        size = GlassTopAppBarDefaults.ButtonSize,
                        modifier = Modifier.glassPopupAnchor(
                            anchor = moreMenuAnchor,
                            cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                            floating = true,
                        ),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.More.toImageVector(),
                            contentDescription = "More",
                            modifier = Modifier
                                .size(28.dp)
                                .glassPopupAnchorContent(moreMenuAnchor),
                        )
                    }
                }
            },
            alternate = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassTipIconButton(
                        onClick = onUndo,
                        tooltip = stringResource(R.string.home_undo),
                        size = GlassTopAppBarDefaults.ButtonSize,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Undo.toImageVector(),
                            contentDescription = stringResource(R.string.home_undo),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassTipIconButton(
                        onClick = { },
                        tooltip = stringResource(R.string.home_redo),
                        size = GlassTopAppBarDefaults.ButtonSize,
                        enabled = false,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Redo.toImageVector(),
                            contentDescription = stringResource(R.string.home_redo),
                            modifier = Modifier
                                .size(28.dp)
                                .alpha(0.38f),
                        )
                    }
                }
            },
        )
    }
}
