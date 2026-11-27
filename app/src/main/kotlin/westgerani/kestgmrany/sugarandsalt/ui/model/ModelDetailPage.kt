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
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop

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
                    title = modelPackage?.name ?: "模型",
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
                        SmallTitle("模型")
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = "找不到这个模型",
                                summary = "可能已被删除，返回后刷新列表",
                            )
                        }
                    }
                } else {
                    current.readme?.let { readme ->
                        item(key = "model_readme") {
                            SmallTitle("自述")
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
                                        title = "仓库",
                                        endActions = {
                                            Text(
                                                text = "点击跳转",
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
                                        title = "许可证",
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
                        SmallTitle("模型信息")
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = "引擎",
                                summary = if (current.manifest.engine.equals("ncnn", ignoreCase = true)) {
                                    "NCNN"
                                } else {
                                    "ONNX Runtime"
                                },
                            )
                            BasicComponent(
                                title = "输入",
                                summary = with(current.manifest.input) {
                                    "$layout · $dtype · $channels 通道 · $range" + if (dynamic) " · 动态尺寸" else ""
                                },
                            )
                            if (current.manifest.tiling.tileSize > 0) {
                                BasicComponent(
                                    title = "分块",
                                    summary = "${current.manifest.tiling.tileSize} px · 重叠 ${current.manifest.tiling.overlap} px",
                                )
                            }
                        }
                    }
                    item(key = "model_variants") {
                        SmallTitle("模型变体")
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            current.models.forEach { variant ->
                                BasicComponent(
                                    title = variant.name,
                                    summary = buildString {
                                        append("x${variant.scale}")
                                        append(" · ")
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
                        SmallTitle("包信息")
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            BasicComponent(title = "占用空间", summary = current.sizeBytes.toReadableSize())
                            if (current.tags.isNotEmpty()) {
                                BasicComponent(
                                    title = "标签",
                                    summary = current.tags.first(),
                                )
                            }
                            current.manifest.author?.let { author ->
                                if (author.name.isNotBlank()) {
                                    BasicComponent(title = "作者", summary = author.name)
                                }
                                if (author.github.isNotBlank()) {
                                    ArrowPreference(
                                        title = "作者主页",
                                        endActions = {
                                            Text(
                                                text = "点击跳转",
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
                            SmallTitle("模型参数")
                            Card(
                                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            ) {
                                BasicComponent(
                                    title = "暂未接入推理",
                                    summary = "以下参数由模型包声明，后续会生成可调控件",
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

private fun ModelParamSpec.describe(): String = buildString {
    append(type)
    min?.let { append(" · 最小 ").append(it) }
    max?.let { append(" · 最大 ").append(it) }
    step?.let { append(" · 步长 ").append(it) }
    default?.let { append(" · 默认 ").append(it.toString()) }
}

private fun licenseUrl(license: String): String {
    val trimmed = license.trim()
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://spdx.org/licenses/${trimmed.replace(" ", "-")}.html"
    }
}
