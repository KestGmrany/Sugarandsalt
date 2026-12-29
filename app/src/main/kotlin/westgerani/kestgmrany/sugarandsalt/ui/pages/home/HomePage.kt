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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import kotlin.math.PI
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
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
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
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassSecondaryPopup
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Cutout
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore2
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.icon.symbol.Redo
import top.yukonga.miuix.kmp.icon.symbol.Replace
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.layout.CascadingPopupDefaults
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateState
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.data.ModelStore
import westgerani.kestgmrany.sugarandsalt.data.UpscalePackage
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalerFactory
import westgerani.kestgmrany.sugarandsalt.upscale.toUpscaleConfig
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.GlassTipIconButton
import westgerani.kestgmrany.sugarandsalt.ui.utils.TooltipIconButton
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayer
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.segment.SegmentOverlay

private val ToolbarBottomInset = 56.dp
private const val MorphDurationMillis = 320
private const val ToolbarShiftMillis = 220
private const val ImageFadeMillis = 180
private const val ImageMorphMillis = 220
private const val ProcessingFinishMillis = 500
private const val ProcessingExitMillis = 120
private const val ProcessingSceneEnterMillis = 320L
private const val ProcessingEnterMillis = 260
private const val ProcessingParticleEnterMillis = 220
private const val ProcessingParticleDelayMillis = 260
private const val ProcessingBlurRadius = 42f
private const val ProcessingDimAlpha = 0.42f
private const val ProcessingParticleMillis = 9000
private const val MattingDimEnterMillis = 360
private const val MattingDimHoldMillis = 120L
private const val MattingBrightUpMillis = 240
private const val MattingBrightDownMillis = 320
private const val MattingBrightGain = 0.15f
private const val MattingCropAlphaThreshold = 8
private const val ProcessingParticleDefault = 36
private val CardVerticalGap = 12.dp

private enum class PendingDialog { Delete, Save }

private enum class ToolbarAction { Add, Play, Pause }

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
            ModelStore.listPackages(context) to (keepId ?: ModelStore.selectedId(context))
        }
        models = loaded.first
        modelsLoaded = true
        val targetId = loaded.second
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
    LaunchedEffect(selectedModelId) {
        val id = selectedModelId ?: return@LaunchedEffect
        withContext(Dispatchers.IO) { ModelStore.setSelectedId(context, id) }
    }

    var showModelMenu by remember { mutableStateOf(false) }
    val modelMenuOnTop by remember(navScope) { computedStateOf { navScope.relativeDepth == 0f } }
    LaunchedEffect(modelMenuOnTop) {
        if (modelMenuOnTop && modelsLoaded) modelsRefresh++
    }
    LaunchedEffect(showModelMenu) {
        if (showModelMenu) modelsRefresh++
    }
    val modelMenuAnchor = rememberGlassPopupAnchor()
    val modelTitleInteraction = remember { MutableInteractionSource() }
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
    var showMoreMenu by remember { mutableStateOf(false) }
    val moreMenuAnchor = rememberGlassPopupAnchor()
    var pendingRoute by remember { mutableStateOf<Route?>(null) }
    var showTunePopup by remember { mutableStateOf(false) }
    val tunePopupAnchor = rememberGlassPopupAnchor()

    val modelsLabel = stringResource(R.string.models_title)
    val settingsLabel = stringResource(R.string.settings_title)
    val moreEntries = remember(navigator, modelsLabel, settingsLabel) {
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
        OutputFormats.firstOrNull { it.mimeType == imageState.mimeType } ?: OutputFormats.first()
    } else {
        selectedFormat
    }
    val effectiveFormat = if (mattingModel) OutputFormats.first() else sourceFormat
    val qualityEnabled = effectiveFormat.compressFormat != Bitmap.CompressFormat.PNG
    fun taskIcon(modelPackage: UpscalePackage): ImageVector =
        if (modelPackage.manifest.task.equals("matting", ignoreCase = true)) {
            MiuixIcons.Symbol.Cutout.toImageVector()
        } else {
            MiuixIcons.Symbol.AiScan.toImageVector()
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

    var pickToken by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var processingProgress by remember { mutableFloatStateOf(0f) }
    var processingSwap by remember { mutableStateOf(false) }
    var processingReportAt by remember { mutableLongStateOf(0L) }
    var processingInterval by remember { mutableLongStateOf(0L) }
    val processingDrain = remember { Animatable(1f) }
    val processingScene = remember { Animatable(0f) }
    val processingBlur = remember { Animatable(0f) }
    val processingParticles = remember { Animatable(0f) }
    val mattingDim = remember { Animatable(0f) }
    val mattingBright = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        mattingDim.snapTo(if (imageState.mattingBase != null) 1f else 0f)
    }
    LaunchedEffect(running) {
        if (running) {
            processingDrain.snapTo(1f)
            processingReportAt = 0L
            processingInterval = 0L
            launch {
                processingBlur.animateTo(1f, tween(ProcessingEnterMillis, easing = LinearEasing))
            }
            launch {
                processingScene.animateTo(1f, tween(ProcessingEnterMillis, easing = LinearEasing))
            }
            launch {
                processingParticles.animateTo(
                    1f,
                    tween(
                        ProcessingParticleEnterMillis,
                        delayMillis = ProcessingParticleDelayMillis,
                        easing = LinearEasing,
                    ),
                )
            }
        } else {
            processingBlur.animateTo(0f, tween(ProcessingExitMillis, easing = LinearEasing))
            processingScene.animateTo(0f, tween(ProcessingExitMillis, easing = LinearEasing))
            processingParticles.animateTo(0f, tween(ProcessingExitMillis, easing = LinearEasing))
        }
    }
    LaunchedEffect(processingProgress, running) {
        if (!running) return@LaunchedEffect
        val progress = processingProgress
        if (progress <= 0f) return@LaunchedEffect
        val duration = if (processingInterval > 0L) {
            (processingInterval / 1_000_000L).toInt().coerceIn(300, 4000)
        } else {
            ProcessingFinishMillis * 2
        }
        processingDrain.animateTo(1f - progress, tween(duration, easing = LinearEasing))
    }
    var runToken by remember { mutableIntStateOf(0) }
    // Result state: the processed frame is on screen and can be undone / redone.
    var resultState by remember { mutableStateOf(false) }
    var undoRequest by remember { mutableIntStateOf(0) }
    var redoRequest by remember { mutableIntStateOf(0) }
    // The processed frame stays around so redo can bring it back without re-running the model.
    var processedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var segmentSource by remember { mutableStateOf<Bitmap?>(null) }
    var segmentResult by remember { mutableStateOf<Bitmap?>(null) }
    var segmentRunning by remember { mutableStateOf(false) }
    var segmentClosing by remember { mutableStateOf(false) }

    LaunchedEffect(imageState.uri, pickToken) {
        segmentSource = null
        segmentResult = null
        segmentRunning = false
        segmentClosing = false
        resultState = false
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
            return@LaunchedEffect
        }
        if (imageState.decodedUri == uri) return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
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
        running = true
        processingProgress = 0f
        imageState.mattingBase = null
        mattingDim.snapTo(0f)
        mattingBright.snapTo(0f)
        delay(ProcessingSceneEnterMillis)
        val output = withContext(Dispatchers.IO) {
            runCatching {
                val upscaler = UpscalerFactory.create(
                    model = model,
                    onnxConfig = appState.toUpscaleConfig(),
                    workDir = context.cacheDir,
                )
                upscaler.use {
                    it.upscale(source) { value ->
                        val now = System.nanoTime()
                        if (processingReportAt != 0L) {
                            processingInterval = (now - processingReportAt).coerceAtLeast(0L)
                        }
                        processingReportAt = now
                        processingProgress = value.coerceIn(0f, 1f)
                    }
                }
            }.getOrNull()
        }
        if (output != null) {
            processingSwap = true
            imageState.mattingBase = if (model.isMatting) source else null
            imageState.bitmap = output
            imageState.revealed = true
            imageState.processed = true
            processedBitmap = output
            resultState = true
        }
        running = false
    }

    LaunchedEffect(saveToken) {
        if (saveToken == 0) return@LaunchedEffect
        val ready = segmentResult
        val source = imageState.bitmap
        if (ready == null && source == null) return@LaunchedEffect
        val format = effectiveFormat
        val bitmap = ready ?: run {
            val base = source!!
            if (mattingModel && appState.mattingAutoCrop) {
                withContext(Dispatchers.Default) { cropAlphaBounds(base) }
            } else {
                base
            }
        }
        val saved = withContext(Dispatchers.IO) {
            runCatching { saveBitmapToGallery(context, bitmap, format, appState.outputQuality) }.getOrDefault(false)
        }
        Toast.makeText(
            context,
            context.getString(if (saved) R.string.home_saved else R.string.home_save_failed),
            Toast.LENGTH_SHORT,
        ).show()
    }

    val blurEnabled = appState.blurEnabled
    val sceneBitmap = imageState.bitmap
    val sceneSource = imageState.decodedUri?.toString()
    var shownBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var shownSource by remember { mutableStateOf<String?>(null) }
    val segmentModel = remember(models, selectedModel, selectedVariant) {
        models.getOrNull(selectedModel)?.models?.getOrNull(selectedVariant)?.takeIf { it.isMatting }
            ?: models.asSequence().flatMap { it.models.asSequence() }.firstOrNull { it.isMatting }
    }
    val sceneAlpha = remember { Animatable(0f) }
    val sceneRatio = remember { Animatable(1f) }
    val scenePlaceholder = remember { Animatable(0f) }

    var undoSwap by remember { mutableStateOf(false) }
    var undoOverlay by remember { mutableStateOf<Bitmap?>(null) }
    val undoAlpha = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val closeResult: () -> Unit = {
        if (!running && !segmentRunning) {
            segmentResult = null
            segmentSource = null
            segmentClosing = false
            processedBitmap = null
            resultState = false
            undoRequest = 0
            redoRequest = 0
            imageState.bitmap = imageState.originalBitmap
            imageState.revealed = false
            imageState.processed = false
            imageState.mattingBase = null
            scope.launch {
                mattingDim.snapTo(0f)
                mattingBright.snapTo(0f)
            }
        }
    }
    LaunchedEffect(undoRequest) {
        if (undoRequest == 0) return@LaunchedEffect
        segmentResult = null
        segmentSource = null
        val original = imageState.originalBitmap ?: return@LaunchedEffect
        if (mattingDim.value > 0.001f) {
            mattingDim.animateTo(0f, tween(MattingDimEnterMillis, easing = LinearEasing))
        }
        mattingBright.snapTo(0f)
        undoAlpha.snapTo(1f)
        undoOverlay = shownBitmap
        undoSwap = true
        processedBitmap = imageState.bitmap
        imageState.bitmap = original
        imageState.revealed = false
        imageState.processed = false
        resultState = false
        undoAlpha.animateTo(0f, tween(ImageMorphMillis, easing = LinearEasing))
        undoOverlay = null
        imageState.mattingBase = null
    }
    LaunchedEffect(redoRequest) {
        if (redoRequest == 0) return@LaunchedEffect
        val processed = processedBitmap ?: return@LaunchedEffect
        undoAlpha.snapTo(1f)
        undoOverlay = shownBitmap
        undoSwap = true
        imageState.bitmap = processed
        imageState.revealed = true
        imageState.processed = true
        resultState = true
        undoAlpha.animateTo(0f, tween(ImageMorphMillis, easing = LinearEasing))
        undoOverlay = null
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
            processingSwap = false
            shownBitmap = target
            shownSource = sceneSource
            shownPick = pickToken
            sceneRatio.snapTo(ratio)
            scenePlaceholder.snapTo(0f)
            sceneAlpha.snapTo(1f)
            mattingBright.snapTo(0f)
            mattingDim.snapTo(0f)
            if (imageState.mattingBase != null) {
                while (
                    processingScene.value > 0.001f ||
                    processingParticles.value > 0.001f ||
                    processingBlur.value > 0.001f
                ) {
                    delay(16)
                }
                delay(60)
                mattingDim.animateTo(1f, tween(MattingDimEnterMillis, easing = LinearEasing))
                delay(MattingDimHoldMillis)
                mattingBright.animateTo(1f, tween(MattingBrightUpMillis, easing = LinearEasing))
                mattingBright.animateTo(0f, tween(MattingBrightDownMillis, easing = LinearEasing))
            }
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
            sceneAlpha.snapTo(0f)
            sceneAlpha.animateTo(1f, tween(ImageFadeMillis))
            return@LaunchedEffect
        }
        if (pickToken != shownPick && imageState.decodedUri == null) {
            return@LaunchedEffect
        }
        val repick = pickToken != shownPick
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
    val currentModelTitle = models.getOrNull(selectedModel)?.let { modelPackage ->
        val variant = modelPackage.models.getOrNull(selectedVariant)
        if (modelPackage.models.size > 1 && variant != null) {
            "${modelPackage.name} ${variant.name}"
        } else {
            modelPackage.name
        }
    } ?: stringResource(R.string.home_no_model)
    val canRun = !hasImage || running || segmentRunning || hasModel
    val canSave = hasImage && !running && !segmentRunning && (imageState.processed || segmentResult != null)

    // Hold the screen on only while a model is actually running, never merely pointing at the toggle.
    val keepScreenOn = appState.keepScreenOnWhileRunning && (running || segmentRunning)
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
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = "",
                    showTopAppBar = true,
                    isWideScreen = isWideScreen,
                    expandable = false,
                    scrollBehavior = scrollBehavior,
                    isContentScrolled = contentUnderTopBar,
                    color = barColor,
                    navigationIcon = {
                        AnimatedContent(
                            targetState = resultState,
                            transitionSpec = {
                                (fadeIn(tween(ToolbarShiftMillis)) + scaleIn(initialScale = 0.9f, animationSpec = tween(ToolbarShiftMillis))) togetherWith
                                    (fadeOut(tween(ToolbarShiftMillis)) + scaleOut(targetScale = 0.9f, animationSpec = tween(ToolbarShiftMillis)))
                            },
                            label = "topBarNav",
                        ) { inResult ->
                        if (inResult) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 16.dp)
                                    .height(GlassTopAppBarDefaults.ButtonSize),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassTipIconButton(
                                    onClick = { closeResult() },
                                    tooltip = stringResource(R.string.common_close),
                                    size = GlassTopAppBarDefaults.ButtonSize,
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.Close1.toImageVector(),
                                        contentDescription = stringResource(R.string.common_close),
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        } else Row(
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .height(GlassTopAppBarDefaults.ButtonSize)
                                .glassPopupAnchor(
                                    anchor = modelMenuAnchor,
                                    cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = modelTitleInteraction,
                                        indication = null,
                                    ) { showModelMenu = true }
                                    .glassPress(modelTitleInteraction)
                                    .alpha(if (modelsLoaded) 1f else 0f)
                                    .glassPopupAnchorContent(modelMenuAnchor),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Text(
                                    text = currentModelTitle,
                                    style = MiuixTheme.textStyles.title4,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = MiuixIcons.Symbol.ExpandMore2.toImageVector(),
                                    contentDescription = stringResource(R.string.home_select_model),
                                    tint = Color(0xFF999999),
                                )
                            }
                        }
                        }
                    },
                    actions = {
                        AnimatedContent(
                            targetState = resultState,
                            transitionSpec = {
                                (fadeIn(tween(ToolbarShiftMillis)) + scaleIn(initialScale = 0.9f, animationSpec = tween(ToolbarShiftMillis))) togetherWith
                                    (fadeOut(tween(ToolbarShiftMillis)) + scaleOut(targetScale = 0.9f, animationSpec = tween(ToolbarShiftMillis)))
                            },
                            label = "topBarActions",
                        ) { inResult ->
                        if (inResult) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GlassTipIconButton(
                                    onClick = { if (!running && !segmentRunning) undoRequest += 1 },
                                    tooltip = stringResource(R.string.home_undo),
                                    size = GlassTopAppBarDefaults.ButtonSize,
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.Undo.toImageVector(),
                                        contentDescription = stringResource(R.string.home_undo),
                                        modifier = Modifier.size(28.dp).alpha(
                                            if (imageState.processed && !running) 1f else 0.38f,
                                        ),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                GlassTipIconButton(
                                    onClick = { if (!running && !segmentRunning) redoRequest += 1 },
                                    tooltip = stringResource(R.string.home_redo),
                                    size = GlassTopAppBarDefaults.ButtonSize,
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.Redo.toImageVector(),
                                        contentDescription = stringResource(R.string.home_redo),
                                        modifier = Modifier.size(28.dp).alpha(
                                            if (!imageState.processed && processedBitmap != null && !running) 1f else 0.38f,
                                        ),
                                    )
                                }
                            }
                        } else {
                        GlassTipIconButton(
                            onClick = { if (!mattingModel) showTunePopup = !showTunePopup },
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
                        Spacer(Modifier.width(8.dp))
                        GlassTipIconButton(
                            onClick = { showMoreMenu = !showMoreMenu },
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
                        }
                    },
                )
            }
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
                                .aspectRatio(sceneRatio.value),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                    .graphicsLayer { alpha = scenePlaceholder.value },
                            )
                            imageState.mattingBase?.let { base ->
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        bitmap = base.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                clip = true
                                                val radius = processingBlur.value * ProcessingBlurRadius
                                                renderEffect = if (blurEnabled && radius > 0.5f) {
                                                    BlurEffect(radius, radius, TileMode.Clamp)
                                                } else {
                                                    null
                                                }
                                            },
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
                                        alpha = sceneAlpha.value
                                        clip = true
                                        val radius = processingBlur.value * ProcessingBlurRadius
                                        renderEffect = if (blurEnabled && radius > 0.5f) {
                                            BlurEffect(radius, radius, TileMode.Clamp)
                                        } else {
                                            null
                                        }
                                    },
                            )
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
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = processingScene.value * ProcessingDimAlpha }
                                    .background(Color.Black),
                            )
                            ProcessingParticles(
                                progress = { (1f - processingDrain.value).coerceIn(0f, 1f) },
                                presence = { processingParticles.value },
                                active = running,
                                count = ProcessingParticleDefault,
                            )
                            segmentSource?.let { source ->
                                SegmentOverlay(
                                    source = source,
                                    model = segmentModel,
                                    config = appState.toUpscaleConfig(),
                                    closing = segmentClosing,
                                    modifier = Modifier.fillMaxSize(),
                                    onResult = { result ->
                                        segmentResult = result
                                        segmentRunning = false
                                        processedBitmap = result
                                        resultState = true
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
            AnimatedVisibility(
                visible = toolbarVisible,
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
                                tooltip = stringResource(R.string.home_delete_image),
                                onClick = {
                                    pendingDialog = PendingDialog.Delete
                                    toolbarVisible = false
                                },
                                enabled = imageState.uri != null && !running,
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Delete.toImageVector(),
                                    contentDescription = stringResource(R.string.home_delete_image),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .alpha(if (imageState.uri != null && !running) 1f else 0.38f),
                                )
                            }
                            TooltipIconButton(
                                tooltip = stringResource(R.string.home_save_image),
                                onClick = {
                                    pendingDialog = PendingDialog.Save
                                    toolbarVisible = false
                                },
                                enabled = canSave,
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Save.toImageVector(),
                                    contentDescription = stringResource(R.string.home_save_image),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .alpha(if (canSave) 1f else 0.38f),
                                )
                            }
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
                                            if (segmentSource != null) {
                                                segmentClosing = true
                                            }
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
                                enabled = if (running || segmentRunning) true else canRun,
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
                                            },
                                            contentDescription = when (action) {
                                                ToolbarAction.Add -> stringResource(R.string.home_upload_image)
                                                ToolbarAction.Play -> stringResource(R.string.home_run)
                                                ToolbarAction.Pause -> stringResource(R.string.home_stop_running)
                                            },
                                            tint = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .alpha(
                                                    if (imageState.processed && !running) 1f
                                                    else if (canRun) 1f
                                                    else 0.38f,
                                                ),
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
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Text(
                                    text = currentModelTitle,
                                    style = MiuixTheme.textStyles.title4,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = MiuixIcons.Symbol.ExpandMore2.toImageVector(),
                                    contentDescription = stringResource(R.string.home_select_model),
                                    tint = Color(0xFF999999),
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
                            models.forEachIndexed { index, modelPackage ->
                                val rowBounds = remember(index, modelPackage.id) { mutableStateOf(Rect.Zero) }
                                val variants = modelPackage.models
                                GlassPopupItem(
                                    text = modelPackage.name,
                                    icon = taskIcon(modelPackage),
                                    selected = variants.size == 1 && selectedModel == index,
                                    showArrow = variants.size > 1,
                                    arrowRotation = {
                                        if (modelMenuPackage?.id == modelPackage.id) {
                                            modelMenuArrow.value * (1f - modelMenuAnchor.secondaryBackProgress)
                                        } else {
                                            0f
                                        }
                                    },
                                    modifier = Modifier.onGloballyPositioned { coordinates ->
                                        if (modelMenuPackage == null) {
                                            rowBounds.value = coordinates.boundsInWindow()
                                        }
                                    },
                                    onClick = {
                                        if (variants.size > 1) {
                                            modelMenuRowBounds = rowBounds.value
                                            modelMenuPackage = modelPackage
                                            modelMenuOpen = true
                                        } else {
                                            selectedModel = index
                                            selectedVariant = 0
                                            showModelMenu = false
                                        }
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
                            Toast.makeText(context, context.getString(R.string.home_deleted), Toast.LENGTH_SHORT).show()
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

// Cheap deterministic hash: the same seed always yields the same value between 0 and 1, which keeps
// the particle field stable across recompositions without allocating random state.
private fun particleHash(seed: Int): Float {
    var value = seed * 1103515245 + 12345
    value = value xor (value shr 13)
    value *= 1274126177
    return ((value and 0x7FFFFFFF) % 10000) / 10000f
}

private class ProcessingTimeHolder(var value: Float = 0f)

@Composable
private fun ProcessingParticles(
    progress: () -> Float,
    presence: () -> Float,
    active: Boolean,
    count: Int,
) {
    val transition = rememberInfiniteTransition(label = "processingParticles")
    val frame = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(ProcessingParticleMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "processingParticleFrame",
    )
    val baseNanos = remember { System.nanoTime() }
    val held = remember { ProcessingTimeHolder() }
    Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
        frame.value
        val elapsedSeconds = if (active) {
            ((System.nanoTime() - baseNanos) / 1_000_000_000f).also { held.value = it }
        } else {
            held.value
        }
        val fade = (1f - progress() * 0.45f).coerceIn(0.35f, 1f) * presence()
        repeat(count) { index ->
            val rate = 0.40f + particleHash(index * 13 + 5) * 0.20f
            val offset = particleHash(index * 29 + 11)
            val clock = elapsedSeconds * rate + offset
            val cycle = clock.toInt()
            val phase = clock - cycle
            val alpha = sin(phase * PI.toFloat()).coerceAtLeast(0f).pow(0.7f) * fade * 0.85f
            if (alpha > 0.02f) {
                val seed = cycle * 97 + index * 31
                val x = size.width * particleHash(seed)
                val y = size.height * particleHash(seed + 17)
                val sizeRatio = particleHash(seed + 41)
                val baseRadius = (0.5f + sizeRatio * sizeRatio * 2.2f) * density
                val radius = baseRadius * (0.35f + 0.85f * sin(phase * PI.toFloat()))
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(x, y),
                )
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
    stream.use { target.compress(format.compressFormat, quality, it) }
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

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
