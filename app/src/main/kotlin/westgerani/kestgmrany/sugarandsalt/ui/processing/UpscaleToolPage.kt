@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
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
import westgerani.kestgmrany.sugarandsalt.upscale.ModelStore
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleModel
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalerFactory
import westgerani.kestgmrany.sugarandsalt.upscale.toNcnnOptions
import westgerani.kestgmrany.sugarandsalt.upscale.toUpscaleConfig
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import java.io.File

@Composable
fun UpscaleToolPage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val appState = LocalAppState.current
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var models by remember { mutableStateOf<List<UpscaleModel>>(emptyList()) }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var result by remember { mutableStateOf<Bitmap?>(null) }
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        models = withContext(Dispatchers.IO) { ModelStore.listModels(context) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            source = decodeBitmap(context, uri)
            result = null
            status = ""
        }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive, scrollBehavior) {
                AdaptiveTopAppBar(
                    title = "超分",
                    showTopAppBar = true,
                    isWideScreen = isWideScreen,
                    scrollBehavior = scrollBehavior,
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
        val contentPadding = pageContentPadding(innerPadding, padding, isWideScreen)
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                state = lazyListState,
                contentPadding = contentPadding,
                modifier = Modifier.pageScrollModifiers(
                    true,
                    true,
                    scrollBehavior,
                ),
            ) {
                item(key = "upscaleSource") {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = "选择图片",
                            summary = source?.let { "${it.width}×${it.height}" } ?: "未选择",
                            onClick = {
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        )
                        val preview = source
                        if (preview != null) {
                            Image(
                                bitmap = preview.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height(180.dp).padding(12.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                }
                item(key = "upscaleModel") {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        if (models.isEmpty()) {
                            BasicComponent(
                                title = "还没有导入模型",
                                summary = "先在模型页导入 ONNX 或 NCNN 模型",
                            )
                        } else {
                            AdaptiveDropdownPreference(
                                backdrop = backdrop,
                                title = "模型",
                                summary = models.getOrNull(selectedIndex.coerceIn(0, models.lastIndex))
                                    ?.let { "${it.scale}x · ${it.sizeBytes / 1024 / 1024}MB" },
                                items = models.map { it.name },
                                selectedIndex = selectedIndex.coerceIn(0, models.lastIndex),
                                onSelectedIndexChange = { selectedIndex = it },
                            )
                        }
                    }
                }
                item(key = "upscaleRun") {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Button(
                                onClick = {
                                    val bitmap = source ?: return@Button
                                    val model = models.getOrNull(selectedIndex) ?: return@Button
                                    running = true
                                    progress = 0f
                                    result = null
                                    status = "正在加载模型"
                                    scope.launch(Dispatchers.Default) {
                                        val started = SystemClock.elapsedRealtime()
                                        val outcome = runCatching {
                                            UpscalerFactory.create(
                                                model = model,
                                                ncnnOptions = appState.toNcnnOptions(),
                                                onnxConfig = appState.toUpscaleConfig(),
                                                workDir = File(context.filesDir, "upscale"),
                                            ).use { upscaler ->
                                                upscaler.upscale(bitmap) { value -> progress = value }
                                            }
                                        }
                                        val elapsed = SystemClock.elapsedRealtime() - started
                                        outcome.onSuccess { output ->
                                            result = output
                                            status = "完成 耗时 ${elapsed}ms → ${output.width}×${output.height}"
                                        }.onFailure {
                                            status = "失败 ${it.javaClass.simpleName}: ${it.message}"
                                        }
                                        running = false
                                    }
                                },
                                enabled = !running && source != null && models.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (running) "运行中 ${(progress * 100).toInt()}%" else "开始超分",
                                )
                            }
                            if (status.isNotEmpty()) {
                                Text(
                                    text = status,
                                    modifier = Modifier.padding(top = 8.dp),
                                    fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
                val output = result
                if (output != null) {
                    item(key = "upscaleResult") {
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(
                                    text = "结果 ${output.width}×${output.height}",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                Image(
                                    bitmap = output.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxWidth().height(240.dp).padding(top = 8.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        }
                    }
                }
                item(key = "upscaleSpacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(lazyListState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                trackPadding = contentPadding,
            )
        }
    }
}

private fun decodeBitmap(
    context: Context,
    uri: Uri,
    maxSide: Int = 1024,
): Bitmap? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxSide || bounds.outHeight / sampleSize > maxSide) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}.getOrNull()
