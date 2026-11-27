@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalAppState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateAppState
import westgerani.kestgmrany.sugarandsalt.upscale.NcnnUpscaler
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop

@Composable
fun NcnnSettingsPage(
    padding: PaddingValues,
) {
    val appState = LocalAppState.current
    val updateAppState = LocalUpdateAppState.current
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
    var gpuDevices by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        gpuDevices = withContext(Dispatchers.IO) { NcnnUpscaler.gpuDevices() }
    }

    val gpuDeviceItems = remember(gpuDevices) { listOf("自动（优先独显）") + gpuDevices }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = "NCNN",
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
                item(key = "ncnnOptions") {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = "启用 Vulkan",
                            summary = "用 GPU 推理；设备没有可用 Vulkan 时会自动退回 CPU",
                            checked = appState.upscaleVulkan,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleVulkan = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "GPU 设备",
                            summary = when {
                                gpuDevices.isEmpty() -> "没有检测到 Vulkan 设备，只能走 CPU"
                                gpuDevices.size == 1 -> "只有 1 个设备：${gpuDevices.first()}"
                                else -> "检测到 ${gpuDevices.size} 个设备，一般保持自动"
                            },
                            items = gpuDeviceItems,
                            selectedIndex = (appState.upscaleNcnnGpuDevice + 1)
                                .coerceIn(0, gpuDeviceItems.size - 1),
                            enabled = gpuDevices.size > 1,
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleNcnnGpuDevice = if (index == 0) -1 else index - 1,
                                    )
                                }
                            },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "线程数",
                            summary = "CPU 推理线程数，一般等于大核数量",
                            items = UpscaleThreadOptions,
                            selectedIndex = appState.upscaleNcnnThreads,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleNcnnThreads = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "分块大小",
                            summary = "每块边长：越大越快，内存占用和 OOM 风险也越大",
                            items = UpscaleTileSizeOptions,
                            selectedIndex = appState.upscaleNcnnTileSize,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleNcnnTileSize = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "分块重叠",
                            summary = "相邻块共享的像素：越大接缝越少，计算量增加",
                            items = UpscaleTileOverlapOptions,
                            selectedIndex = appState.upscaleNcnnTileOverlap,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleNcnnTileOverlap = it) } },
                        )
                        SwitchPreference(
                            title = "FP16 打包",
                            summary = "GPU 上以半精度打包权重，省显存；个别模型会掉精度",
                            checked = appState.upscaleNcnnFp16Packed,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Packed = it) } },
                        )
                        SwitchPreference(
                            title = "FP16 存储",
                            summary = "中间张量用半精度存储，省内存",
                            checked = appState.upscaleNcnnFp16Storage,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Storage = it) } },
                        )
                        SwitchPreference(
                            title = "FP16 运算",
                            summary = "用半精度做算术，最快但精度最低",
                            checked = appState.upscaleNcnnFp16Arithmetic,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Arithmetic = it) } },
                        )
                        SwitchPreference(
                            title = "打包布局",
                            summary = "把通道打包进向量寄存器，通常应保持开启",
                            checked = appState.upscaleNcnnPackingLayout,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnPackingLayout = it) } },
                        )
                        SwitchPreference(
                            title = "BF16 存储",
                            summary = "用 bfloat16 存中间张量，兼顾精度与内存",
                            checked = appState.upscaleNcnnBf16Storage,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnBf16Storage = it) } },
                        )
                        SwitchPreference(
                            title = "BF16 打包",
                            summary = "bfloat16 打包权重，仅在支持 BF16 的设备上有意义",
                            checked = appState.upscaleNcnnBf16Packed,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnBf16Packed = it) } },
                        )
                        SwitchPreference(
                            title = "INT8 推理",
                            summary = "启用低精度整型推理路径，仅量化模型有效",
                            checked = appState.upscaleNcnnInt8Inference,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnInt8Inference = it) } },
                        )
                        SwitchPreference(
                            title = "INT8 存储",
                            summary = "中间张量用 int8 存储",
                            checked = appState.upscaleNcnnInt8Storage,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnInt8Storage = it) } },
                        )
                        SwitchPreference(
                            title = "INT8 打包",
                            summary = "int8 权重打包布局",
                            checked = appState.upscaleNcnnInt8Packed,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnInt8Packed = it) } },
                        )
                        SwitchPreference(
                            title = "INT8 运算",
                            summary = "int8 算术指令，需要设备支持 dot 指令",
                            checked = appState.upscaleNcnnInt8Arithmetic,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnInt8Arithmetic = it) } },
                        )
                        SwitchPreference(
                            title = "Winograd 卷积",
                            summary = "用小卷积核变换加速 3×3 卷积",
                            checked = appState.upscaleNcnnWinograd,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnWinograd = it) } },
                        )
                        SwitchPreference(
                            title = "SGEMM 卷积",
                            summary = "1×1 卷积走矩阵乘，通常更快",
                            checked = appState.upscaleNcnnSgemm,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnSgemm = it) } },
                        )
                        SwitchPreference(
                            title = "Winograd 2×3",
                            summary = "2×3 变换分支，调试或对比时用",
                            checked = appState.upscaleNcnnWinograd23,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnWinograd23 = it) } },
                        )
                        SwitchPreference(
                            title = "Winograd 4×3",
                            summary = "4×3 变换分支",
                            checked = appState.upscaleNcnnWinograd43,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnWinograd43 = it) } },
                        )
                        SwitchPreference(
                            title = "Winograd 6×3",
                            summary = "6×3 变换分支，寄存器压力最大",
                            checked = appState.upscaleNcnnWinograd63,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnWinograd63 = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "OpenMP 自旋等待",
                            summary = "线程空闲后自旋等待下一批任务的时间，0 表示不自旋",
                            items = UpscaleOpenmpOptions,
                            selectedIndex = appState.upscaleNcnnOpenmpBlocktime,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleNcnnOpenmpBlocktime = it) } },
                        )
                        SwitchPreference(
                            title = "本地内存池",
                            summary = "每层自行分配内存池，减少锁竞争",
                            checked = appState.upscaleNcnnLocalPoolAllocator,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnLocalPoolAllocator = it) } },
                        )
                        SwitchPreference(
                            title = "精简加载模式",
                            summary = "只解析模型实际用到的层，加载更快",
                            checked = appState.upscaleNcnnLightmode,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnLightmode = it) } },
                        )
                        SwitchPreference(
                            title = "Shader 本地内存",
                            summary = "GPU 上用本地内存做暂存，可提速",
                            checked = appState.upscaleNcnnShaderLocalMemory,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnShaderLocalMemory = it) } },
                        )
                        SwitchPreference(
                            title = "协同矩阵",
                            summary = "GPU 上用矩阵指令加速，需要设备支持",
                            checked = appState.upscaleNcnnCooperativeMatrix,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnCooperativeMatrix = it) } },
                        )
                        SwitchPreference(
                            title = "Subgroup 优化",
                            summary = "GPU 上用 subgroup 指令，部分驱动上反而更慢",
                            checked = appState.upscaleNcnnSubgroupOps,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnSubgroupOps = it) } },
                        )
                        SwitchPreference(
                            title = "权重放主机内存",
                            summary = "GPU 推理时权重留在主机侧，省显存但每次要上传",
                            checked = appState.upscaleNcnnWeightsInHostMemory,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnWeightsInHostMemory = it) } },
                        )
                        SwitchPreference(
                            title = "mmap 加载模型",
                            summary = "用内存映射读取权重，加载更快、峰值内存更低",
                            checked = appState.upscaleNcnnMappedModelLoading,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnMappedModelLoading = it) } },
                        )
                        SwitchPreference(
                            title = "A53/A55 优化内核",
                            summary = "针对小核调优的卷积实现，小核设备上更省电",
                            checked = appState.upscaleNcnnA53A55Kernel,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnA53A55Kernel = it) } },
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
