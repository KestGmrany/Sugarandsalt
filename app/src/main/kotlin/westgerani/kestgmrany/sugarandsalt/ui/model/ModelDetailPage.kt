@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.model

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalAppState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.upscale.ModelParamSpec
import westgerani.kestgmrany.sugarandsalt.upscale.ModelStore
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalePackage
import westgerani.kestgmrany.sugarandsalt.upscale.WeightPrecision
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R

@Composable
fun ModelDetailPage(
    modelId: String,
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val appState = LocalAppState.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }

    var modelPackage by remember(modelId) { mutableStateOf<UpscalePackage?>(null) }

    LaunchedEffect(modelId) {
        modelPackage = withContext(Dispatchers.IO) { ModelStore.findPackage(context, modelId) }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = modelPackage?.name ?: stringResource(R.string.model_model),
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
                modifier = Modifier.pageScrollModifiers(
                    true,
                    true,
                    scrollBehavior,
                ),
                contentPadding = contentPadding,
            ) {
                val current = modelPackage
                if (current == null) {
                    item(key = "model_missing") {
                        SmallTitle(stringResource(R.string.model_model))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.model_not_found),
                                summary = stringResource(R.string.model_deleted_hint),
                            )
                        }
                    }
                } else {
                    current.readme?.let { readme ->
                        item(key = "model_readme") {
                            SmallTitle(stringResource(R.string.model_readme))
                            Card(
                                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            ) {
                                Text(
                                    text = readme,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    if (current.manifest.repository != null || current.manifest.license != null) {
                        item(key = "model_links") {
                            Card(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .padding(top = 12.dp)
                                    .padding(bottom = 12.dp),
                            ) {
                                current.manifest.repository?.let { repository ->
                                    ArrowPreference(
                                        title = stringResource(R.string.model_repository),
                                        endActions = {
                                            Text(
                                                text = stringResource(R.string.model_tap_to_open),
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                maxLines = 1,
                                            )
                                        },
                                        onClick = { uriHandler.openUri(repository) },
                                    )
                                }
                                current.manifest.license?.let { license ->
                                    ArrowPreference(
                                        title = stringResource(R.string.model_license),
                                        endActions = {
                                            Text(
                                                text = license,
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        onClick = { uriHandler.openUri(licenseUrl(license)) },
                                    )
                                }
                            }
                        }
                    }
                    item(key = "model_specs") {
                        SmallTitle(stringResource(R.string.model_info))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.model_task),
                                summary = stringResource(
                                    if (current.manifest.task.equals("matting", ignoreCase = true)) {
                                        R.string.processing_matting
                                    } else {
                                        R.string.model_task_upscale
                                    },
                                ),
                            )
                            BasicComponent(
                                title = stringResource(R.string.model_format),
                                summary = if (current.manifest.engine.equals("ncnn", ignoreCase = true)) {
                                    "NCNN"
                                } else {
                                    "ONNX"
                                },
                            )
                            BasicComponent(
                                title = stringResource(R.string.model_weight_precision),
                                summary = current.weightPrecision?.let { value ->
                                    WeightPrecision.label(value) +
                                        if (current.weightPrecisionDetected) {
                                            stringResource(R.string.model_weight_precision_detected)
                                        } else {
                                            ""
                                        }
                                } ?: stringResource(R.string.model_weight_precision_unknown),
                            )
                            BasicComponent(
                                title = stringResource(R.string.model_input),
                                summary = with(current.manifest.input) {
                                    stringResource(R.string.model_input_summary, layout, dtype, channels, range) +
                                        if (dynamic) stringResource(R.string.model_dynamic_suffix) else ""
                                },
                            )
                            if (current.manifest.tiling.tileSize > 0) {
                                BasicComponent(
                                    title = stringResource(R.string.model_tiling),
                                    summary = stringResource(
                                        R.string.model_tiling_summary,
                                        current.manifest.tiling.tileSize,
                                        current.manifest.tiling.overlap,
                                    ),
                                )
                            }
                        }
                    }
                    item(key = "model_variants") {
                        SmallTitle(stringResource(R.string.model_variants))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            current.models.forEach { variant ->
                                BasicComponent(
                                    title = variant.name,
                                    summary = buildString {
                                        if (!current.manifest.task.equals("matting", ignoreCase = true)) {
                                            append("x${variant.scale}")
                                            append(" · ")
                                        }
                                        append(variant.modelFile.name)
                                        variant.weightsFile?.let { weights ->
                                            append(" + ")
                                            append(weights.name)
                                        }
                                    },
                                )
                            }
                        }
                    }
                    item(key = "model_package") {
                        SmallTitle(stringResource(R.string.model_package_info))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(title = stringResource(R.string.model_size), summary = current.sizeBytes.toReadableSize())
                            if (current.tags.isNotEmpty()) {
                                BasicComponent(
                                    title = stringResource(R.string.model_tags),
                                    summary = current.tags.first(),
                                )
                            }
                            current.manifest.author?.let { author ->
                                if (author.name.isNotBlank()) {
                                    BasicComponent(title = stringResource(R.string.model_author), summary = author.name)
                                }
                                if (author.github.isNotBlank()) {
                                    ArrowPreference(
                                        title = stringResource(R.string.model_author_page),
                                        endActions = {
                                            Text(
                                                text = stringResource(R.string.model_tap_to_open),
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                maxLines = 1,
                                            )
                                        },
                                        onClick = { uriHandler.openUri(author.github) },
                                    )
                                }
                            }
                        }
                    }
                    if (current.manifest.params.isNotEmpty()) {
                        item(key = "model_params") {
                            SmallTitle(stringResource(R.string.model_params))
                            Card(
                                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            ) {
                                BasicComponent(
                                    title = stringResource(R.string.model_inference_soon),
                                    summary = stringResource(R.string.model_params_hint),
                                )
                                current.manifest.params.forEach { param ->
                                    BasicComponent(
                                        title = param.label,
                                        summary = param.describe(),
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
private fun ModelParamSpec.describe(): String {
    val parts = mutableListOf(type)
    min?.let { parts += stringResource(R.string.model_param_min, it) }
    max?.let { parts += stringResource(R.string.model_param_max, it) }
    step?.let { parts += stringResource(R.string.model_param_step, it) }
    default?.let { parts += stringResource(R.string.model_param_default, it.toString()) }
    return parts.joinToString(" · ")
}

private fun licenseUrl(license: String): String {
    val trimmed = license.trim()
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://spdx.org/licenses/${trimmed.replace(" ", "-")}.html"
    }
}
