@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.model

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.Ai
import top.yukonga.miuix.kmp.icon.glass.AiScan
import top.yukonga.miuix.kmp.icon.glass.Cutout
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.icon.glass.Info
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalAppState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.upscale.ModelImportResult
import westgerani.kestgmrany.sugarandsalt.upscale.ModelStore
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalePackage
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveIconButton
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import java.util.Locale

@Composable
fun ModelPage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val appState = LocalAppState.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }
    val scope = rememberCoroutineScope()

    var packages by remember { mutableStateOf<List<UpscalePackage>>(emptyList()) }
    var importing by remember { mutableStateOf(false) }
    var importMessage by remember { mutableStateOf<String?>(null) }

    suspend fun reload() {
        packages = withContext(Dispatchers.IO) { ModelStore.listPackages(context) }
    }

    val packagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importing = true
                importMessage = null
                val result = withContext(Dispatchers.IO) { ModelStore.importModel(context, uri) }
                importMessage = when (result) {
                    is ModelImportResult.Success -> "已导入：${result.manifest.name}"
                    is ModelImportResult.Failure -> result.message
                }
                reload()
                importing = false
            }
        }
    }

    val onnxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                importing = true
                importMessage = null
                val result = withContext(Dispatchers.IO) { ModelStore.importOnnxFiles(context, uris) }
                importMessage = when (result) {
                    is ModelImportResult.Success -> "已导入：${result.manifest.name}"
                    is ModelImportResult.Failure -> result.message
                }
                reload()
                importing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        reload()
    }

    fun refreshModel(modelPackage: UpscalePackage) {
        scope.launch {
            val refreshed = withContext(Dispatchers.IO) { ModelStore.reloadModel(modelPackage) }
            importMessage = if (refreshed == null) {
                "刷新失败：${modelPackage.name}"
            } else {
                "已刷新：${refreshed.name}"
            }
            reload()
        }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = "模型管理",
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
                    actions = {
                        AdaptiveIconButton(
                            onClick = { packagePicker.launch(arrayOf("*/*")) },
                            icon = MiuixIcons.Glass.Add,
                            contentDescription = "导入模型包",
                            enabled = !importing,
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
                    topAppBarScrollBehavior,
                ),
                contentPadding = contentPadding,
            ) {
                item(key = "model_import_actions") {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = "导入模型包",
                            summary = "zip 压缩包，内含 info.json 与模型文件",
                            onClick = { packagePicker.launch(arrayOf("*/*")) },
                        )
                        ArrowPreference(
                            title = "导入 ONNX 文件",
                            summary = "直接选 .onnx，可同时选中 .onnx.data 外部数据",
                            onClick = { onnxPicker.launch(arrayOf("*/*")) },
                        )
                    }
                }
                item(key = "model_list") {
                    if (importing) {
                        Card(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = "正在导入…",
                                summary = "解压并校验模型",
                            )
                        }
                    }
                    importMessage?.let { text ->
                        Card(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = "提示",
                                summary = text,
                            )
                        }
                    }
                    PreviewModels.forEach { model ->
                        ModelCard(
                            model = model,
                            onDetails = {},
                            onDelete = {},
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
        }
    }
}

@Composable
private fun ModelBadge(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ModelTag(text: String) {
    Box(
        modifier = Modifier
            .padding(start = 8.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

internal fun Long.toReadableSize(): String {
    if (this < 1024L) return "$this B"
    val units = listOf("KB", "MB", "GB")
    var value = this.toDouble() / 1024.0
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return String.format(Locale.getDefault(), "%.1f %s", value, units[index])
}

private data class ModelCardData(
    val name: String,
    val engine: String,
    val task: ModelTask,
    val scales: String,
    val variants: Int,
    val description: String,
)

private enum class ModelTask(val label: String) {
    Upscale("超分"),
    Matting("抠图"),
}

private val PreviewModels = listOf(
    ModelCardData(
        name = "Real-ESRGAN x4plus",
        engine = "NCNN",
        task = ModelTask.Upscale,
        scales = "4",
        variants = 1,
        description = "这个模型用 GAN 结构做四倍超分，适合把老照片和游戏截图放大；遇到压缩痕迹很重的图容易把噪点一起放大，建议先降噪再处理，另外人物脸部的纹理提升很明显但偶尔会偏锐。",
    ),
    ModelCardData(
        name = "Real-CUGAN pro",
        engine = "NCNN",
        task = ModelTask.Upscale,
        scales = "2/3/4",
        variants = 3,
        description = "三个变体共用一套权重结构，这一行故意写长一点，看看超出两行时会不会被省略号截断。",
    ),
    ModelCardData(
        name = "SwinIR M",
        engine = "ONNX Runtime",
        task = ModelTask.Upscale,
        scales = "4",
        variants = 1,
        description = "短介绍。",
    ),
    ModelCardData(
        name = "BiRefNet portrait",
        engine = "ONNX Runtime",
        task = ModelTask.Matting,
        scales = "",
        variants = 1,
        description = "抠图模型的占位介绍，这一张不显示放大倍数，用来对比徽章数量和左边对齐。",
    ),
)

@Composable
private fun ModelCard(
    model: ModelCardData,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = model.name,
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ModelTag(text = model.engine)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = model.description,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ModelBadge(
                    icon = if (model.task == ModelTask.Matting) MiuixIcons.Glass.Cutout else MiuixIcons.Glass.AiScan,
                    text = model.task.label,
                )
                if (model.task == ModelTask.Upscale) {
                    ModelBadge(icon = MiuixIcons.Photos, text = "x" + model.scales)
                }
                ModelBadge(icon = MiuixIcons.Glass.Ai, text = "${model.variants} 个模型")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = onDetails,
                    backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                    cornerRadius = 20.dp,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Glass.Info,
                        contentDescription = "模型详情",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                    cornerRadius = 20.dp,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Glass.Delete,
                        contentDescription = "删除模型",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
