@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop

@Composable
fun OnnxSettingsPage(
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

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = "ONNX Runtime",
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
                item(key = "onnxOptions") {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "推理后端",
                            summary = "CPU 最通用；XNNPACK 加速 ONNX 推理；NNAPI 尝试用手机 NPU（兼容性差，可能更慢）",
                            items = UpscaleBackendOptions,
                            selectedIndex = appState.upscaleBackend,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleBackend = it) } },
                        )
                        AnimatedVisibility(visible = appState.upscaleBackend == 1) {
                            AdaptiveDropdownPreference(
                                backdrop = backdrop,
                                title = "XNNPACK 线程数",
                                summary = "XNNPACK 的并行线程数，一般等于 CPU 大核数；开太大反而更慢",
                                items = UpscaleThreadOptions,
                                selectedIndex = appState.upscaleXnnpackThreads,
                                onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleXnnpackThreads = it) } },
                            )
                        }
                        AnimatedVisibility(visible = appState.upscaleBackend == 2) {
                            Column {
                                SwitchPreference(
                                    title = "NNAPI 半精度（FP16）",
                                    summary = "允许 NNAPI 用半精度计算，省内存；个别模型会有精度损失",
                                    checked = appState.upscaleNnapiFp16,
                                    onCheckedChange = { updateAppState { state -> state.copy(upscaleNnapiFp16 = it) } },
                                )
                                SwitchPreference(
                                    title = "NNAPI 强制 NCHW 布局",
                                    summary = "强制 NCHW 数据排布，仅用于调试，一般不用开",
                                    checked = appState.upscaleNnapiNchw,
                                    onCheckedChange = { updateAppState { state -> state.copy(upscaleNnapiNchw = it) } },
                                )
                                SwitchPreference(
                                    title = "NNAPI 禁用 CPU",
                                    summary = "强制只用加速器执行，不支持全部算子时整台机器会失败",
                                    checked = appState.upscaleNnapiCpuDisabled,
                                    onCheckedChange = { updateAppState { state -> state.copy(upscaleNnapiCpuDisabled = it) } },
                                )
                                SwitchPreference(
                                    title = "NNAPI 仅用 CPU",
                                    summary = "只走 NNAPI 的 CPU 参考实现，用于排查加速器问题",
                                    checked = appState.upscaleNnapiCpuOnly,
                                    onCheckedChange = { updateAppState { state -> state.copy(upscaleNnapiCpuOnly = it) } },
                                )
                            }
                        }
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "图优化级别",
                            summary = "ONNX 计算图优化强度：越高越快，但首次加载更久",
                            items = UpscaleGraphOptOptions,
                            selectedIndex = appState.upscaleGraphOptLevel,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleGraphOptLevel = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "执行模式",
                            summary = "顺序：一次算一个算子，省内存；并行：多算子同时跑，可能更快",
                            items = UpscaleExecutionModeOptions,
                            selectedIndex = appState.upscaleExecutionMode,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleExecutionMode = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "算子内线程数",
                            summary = "单个算子内部的并行线程数，主要影响卷积速度",
                            items = UpscaleThreadOptions,
                            selectedIndex = appState.upscaleIntraOpThreads,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleIntraOpThreads = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "算子间线程数",
                            summary = "多个算子同时执行的线程数，模型分支多时才有用",
                            items = UpscaleInterOpOptions,
                            selectedIndex = appState.upscaleInterOpThreads,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleInterOpThreads = it) } },
                        )
                        SwitchPreference(
                            title = "禁用会话线程池",
                            summary = "每个会话自建线程池，关掉则共用全局线程池",
                            checked = appState.upscaleDisablePerSessionThreads,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDisablePerSessionThreads = it) } },
                        )
                        SwitchPreference(
                            title = "CPU 内存池",
                            summary = "复用内存分配，减少碎片，一般保持开启",
                            checked = appState.upscaleCpuMemArena,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleCpuMemArena = it) } },
                        )
                        SwitchPreference(
                            title = "内存复用（MemPattern）",
                            summary = "预先规划中间张量内存，减少反复分配",
                            checked = appState.upscaleMemoryPattern,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleMemoryPattern = it) } },
                        )
                        SwitchPreference(
                            title = "确定性计算",
                            summary = "固定计算顺序，结果每次完全一致，但会变慢",
                            checked = appState.upscaleDeterministic,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDeterministic = it) } },
                        )
                        SwitchPreference(
                            title = "非规格化数归零",
                            summary = "把极小的浮点值直接当 0，部分设备上更快",
                            checked = appState.upscaleDenormalAsZero,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDenormalAsZero = it) } },
                        )
                        SwitchPreference(
                            title = "算子内自旋",
                            summary = "线程空转等待下一批任务，减少唤醒开销，但更耗电",
                            checked = appState.upscaleIntraOpSpinning,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleIntraOpSpinning = it) } },
                        )
                        SwitchPreference(
                            title = "算子间自旋",
                            summary = "算子之间空转等待，多算子流水线时有收益",
                            checked = appState.upscaleInterOpSpinning,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleInterOpSpinning = it) } },
                        )
                        SwitchPreference(
                            title = "BF16 GEMM 快速路径",
                            summary = "arm64 上用 bfloat16 矩阵乘加速，个别机型精度略降",
                            checked = appState.upscaleMlasBf16Gemm,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleMlasBf16Gemm = it) } },
                        )
                        SwitchPreference(
                            title = "缓存优化后的模型",
                            summary = "把优化结果写到缓存目录，下次打开模型更快",
                            checked = appState.upscaleOptimizedModel,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleOptimizedModel = it) } },
                        )
                        SwitchPreference(
                            title = "Profiling",
                            summary = "记录每个算子的耗时到缓存目录 profiles/",
                            checked = appState.upscaleProfiling,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleProfiling = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "分块大小",
                            summary = "每次推理的图像块边长：越大越快，但内存占用和 OOM 风险也越大",
                            items = UpscaleTileSizeOptions,
                            selectedIndex = appState.upscaleTileSize,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleTileSize = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = "分块重叠",
                            summary = "相邻块共享的像素：越大拼接缝越少，但计算量增加",
                            items = UpscaleTileOverlapOptions,
                            selectedIndex = appState.upscaleTileOverlap,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleTileOverlap = it) } },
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
