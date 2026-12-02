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
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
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
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R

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
    var cpuCores by remember { mutableStateOf(NcnnUpscaler.CpuCores(0, 0, 0)) }
    var gpuCapabilities by remember { mutableStateOf(NcnnUpscaler.GpuCapabilities()) }
    var gpuDeviceDetails by remember { mutableStateOf(NcnnUpscaler.GpuDetails()) }
    var cpuCaches by remember { mutableStateOf(NcnnUpscaler.CpuCaches(0, 0)) }

    LaunchedEffect(Unit) {
        gpuDevices = withContext(Dispatchers.IO) { NcnnUpscaler.gpuDevices() }
    }

    LaunchedEffect(Unit) {
        cpuCores = withContext(Dispatchers.IO) { NcnnUpscaler.cpuCores() }
    }

    LaunchedEffect(Unit) {
        cpuCaches = withContext(Dispatchers.IO) { NcnnUpscaler.cpuCaches() }
    }

    LaunchedEffect(appState.upscaleNcnnGpuDevice) {
        val index = if (appState.upscaleNcnnGpuDevice >= 0) appState.upscaleNcnnGpuDevice else 0
        gpuCapabilities = withContext(Dispatchers.IO) { NcnnUpscaler.gpuCapabilities(index) }
        gpuDeviceDetails = withContext(Dispatchers.IO) { NcnnUpscaler.gpuDetails(index) }
    }

    val gpuAutoLabel = stringResource(R.string.ncnn_gpu_auto)
    val gpuDeviceItems = remember(gpuDevices, gpuAutoLabel) { listOf(gpuAutoLabel) + gpuDevices }
    val cpuSummary = if (cpuCores.total > 0) {
        " · " + stringResource(R.string.ncnn_cpu_cores, cpuCores.total, cpuCores.big, cpuCores.little)
    } else {
        ""
    }
    val flushDenormalsItems = listOf(
        stringResource(R.string.ncnn_flush_0),
        stringResource(R.string.ncnn_flush_1),
        stringResource(R.string.ncnn_flush_2),
        stringResource(R.string.ncnn_flush_3),
    )
    val cpuPowersaveItems = listOf(
        stringResource(R.string.ncnn_powersave_all),
        stringResource(R.string.ncnn_powersave_little),
        stringResource(R.string.ncnn_powersave_big),
    )

    var showNotice by remember { mutableStateOf(false) }
    var noticeRes by remember { mutableStateOf(R.string.notice_vulkan_toggle) }
    var shownNotices by remember { mutableStateOf(emptySet<Int>()) }
    val showNoticeOnce: (Int) -> Unit = { res ->
        if (res !in shownNotices) {
            noticeRes = res
            showNotice = true
            shownNotices = shownNotices + res
        }
    }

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
                item(key = "ncnnVulkan") {
                    SmallTitle(stringResource(R.string.ncnn_group_gpu))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_vulkan),
                            summary = stringResource(R.string.ncnn_vulkan_desc),
                            checked = appState.upscaleVulkan,
                            onCheckedChange = { on ->
                                if (!on) showNoticeOnce(R.string.notice_vulkan_toggle)
                                updateAppState { state -> state.copy(upscaleVulkan = on) }
                            },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.ncnn_gpu_device),
                            summary = when {
                                gpuDevices.isEmpty() -> stringResource(R.string.ncnn_gpu_none)
                                gpuDevices.size == 1 -> stringResource(R.string.ncnn_gpu_single, gpuDevices.first())
                                else -> stringResource(R.string.ncnn_gpu_count, gpuDevices.size)
                            },
                            items = gpuDeviceItems,
                            selectedIndex = (appState.upscaleNcnnGpuDevice + 1)
                                .coerceIn(0, gpuDeviceItems.size - 1),
                            enabled = appState.upscaleVulkan && gpuDevices.size > 1,
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleNcnnGpuDevice = if (index == 0) -1 else index - 1,
                                    )
                                }
                            },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_shader_local_memory),
                            summary = stringResource(R.string.ncnn_shader_local_memory_desc),
                            checked = appState.upscaleNcnnShaderLocalMemory,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnShaderLocalMemory = it) } },
                            enabled = appState.upscaleVulkan,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_cooperative_matrix),
                            summary = stringResource(R.string.ncnn_cooperative_matrix_desc),
                            checked = appState.upscaleNcnnCooperativeMatrix,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnCooperativeMatrix = it) } },
                            enabled = appState.upscaleVulkan && gpuCapabilities.cooperativeMatrix,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_subgroup_ops),
                            summary = stringResource(R.string.ncnn_subgroup_ops_desc),
                            checked = appState.upscaleNcnnSubgroupOps,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnSubgroupOps = it) } },
                            enabled = appState.upscaleVulkan && gpuCapabilities.subgroupOps,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_weights_host_memory),
                            summary = stringResource(R.string.ncnn_weights_host_memory_desc),
                            checked = appState.upscaleNcnnWeightsInHostMemory,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnWeightsInHostMemory = it) } },
                            enabled = appState.upscaleVulkan,
                        )
                    }
                }
                item(key = "ncnnGpuInfo") {
                    SmallTitle(stringResource(R.string.ncnn_group_gpu_info))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            title = stringResource(R.string.ncnn_gpu_api),
                            summary = gpuDeviceDetails.apiVersion.ifEmpty { UnavailableValue },
                        )
                        BasicComponent(
                            title = stringResource(R.string.ncnn_gpu_workgroup),
                            summary = if (gpuDeviceDetails.workgroupSize > 0) {
                                gpuDeviceDetails.workgroupSize.toString()
                            } else {
                                UnavailableValue
                            },
                        )
                        BasicComponent(
                            title = stringResource(R.string.ncnn_gpu_shared_memory),
                            summary = formatSize(gpuDeviceDetails.sharedMemory),
                        )
                    }
                }
                item(key = "ncnnCpu") {
                    SmallTitle(stringResource(R.string.ncnn_group_cpu))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.ncnn_threads),
                            summary = stringResource(R.string.ncnn_threads_desc) + cpuSummary,
                            items = UpscaleThreadValues.map { stringResource(R.string.engine_threads_format, it) },
                            selectedIndex = appState.upscaleNcnnThreads,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleNcnnThreads = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.ncnn_openmp_blocktime),
                            summary = stringResource(R.string.ncnn_openmp_blocktime_desc),
                            items = UpscaleOpenmpOptions,
                            selectedIndex = appState.upscaleNcnnOpenmpBlocktime,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleNcnnOpenmpBlocktime = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.ncnn_cpu_powersave),
                            summary = stringResource(R.string.ncnn_cpu_powersave_desc),
                            items = cpuPowersaveItems,
                            selectedIndex = appState.upscaleNcnnCpuPowersave
                                .coerceIn(0, cpuPowersaveItems.lastIndex),
                            onSelectedIndexChange = { index ->
                                updateAppState { state -> state.copy(upscaleNcnnCpuPowersave = index) }
                            },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.ncnn_flush_denormals),
                            summary = stringResource(R.string.ncnn_flush_denormals_desc),
                            items = flushDenormalsItems,
                            selectedIndex = appState.upscaleNcnnFlushDenormals
                                .coerceIn(0, flushDenormalsItems.lastIndex),
                            onSelectedIndexChange = { index ->
                                updateAppState { state -> state.copy(upscaleNcnnFlushDenormals = index) }
                            },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_a53a55),
                            summary = stringResource(R.string.ncnn_a53a55_desc),
                            checked = appState.upscaleNcnnA53A55Kernel,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnA53A55Kernel = it) } },
                        )
                        BasicComponent(
                            title = stringResource(R.string.ncnn_cpu_cache),
                            summary = stringResource(
                                R.string.ncnn_cpu_cache_desc,
                                formatSize(cpuCaches.level2),
                                formatSize(cpuCaches.level3),
                            ),
                        )
                    }
                }
                item(key = "ncnnFloat") {
                    SmallTitle(stringResource(R.string.ncnn_group_float))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_fp16_packed),
                            summary = stringResource(R.string.ncnn_fp16_packed_desc),
                            checked = appState.upscaleNcnnFp16Packed,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Packed = it) } },
                            enabled = appState.upscaleVulkan && gpuCapabilities.fp16Packed,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_fp16_storage),
                            summary = stringResource(R.string.ncnn_fp16_storage_desc),
                            checked = appState.upscaleNcnnFp16Storage,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Storage = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_fp16_arithmetic),
                            summary = stringResource(R.string.ncnn_fp16_arithmetic_desc),
                            checked = appState.upscaleNcnnFp16Arithmetic,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Arithmetic = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_fp16_uniform),
                            summary = stringResource(R.string.ncnn_fp16_uniform_desc),
                            checked = appState.upscaleNcnnFp16Uniform,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Uniform = it) } },
                            enabled = appState.upscaleVulkan && gpuCapabilities.fp16Uniform,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_bf16_storage),
                            summary = stringResource(R.string.ncnn_bf16_storage_desc),
                            checked = appState.upscaleNcnnBf16Storage,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnBf16Storage = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_bf16_packed),
                            summary = stringResource(R.string.ncnn_bf16_packed_desc),
                            checked = appState.upscaleNcnnBf16Packed,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnBf16Packed = it) } },
                            enabled = appState.upscaleVulkan && gpuCapabilities.bf16Packed,
                        )
                    }
                }
                item(key = "ncnnQuant") {
                    SmallTitle(stringResource(R.string.ncnn_group_quant))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_inference),
                            summary = stringResource(R.string.ncnn_int8_inference_desc),
                            checked = appState.upscaleNcnnInt8Inference,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_int8_quantized)
                                updateAppState { state -> state.copy(upscaleNcnnInt8Inference = on) }
                            },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_storage),
                            summary = stringResource(R.string.ncnn_int8_storage_desc),
                            checked = appState.upscaleNcnnInt8Storage,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_int8_quantized)
                                updateAppState { state -> state.copy(upscaleNcnnInt8Storage = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Storage,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_packed),
                            summary = stringResource(R.string.ncnn_int8_packed_desc),
                            checked = appState.upscaleNcnnInt8Packed,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_int8_quantized)
                                updateAppState { state -> state.copy(upscaleNcnnInt8Packed = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Packed,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_arithmetic),
                            summary = stringResource(R.string.ncnn_int8_arithmetic_desc),
                            checked = appState.upscaleNcnnInt8Arithmetic,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_int8_quantized)
                                updateAppState { state -> state.copy(upscaleNcnnInt8Arithmetic = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Arithmetic,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_uniform),
                            summary = stringResource(R.string.ncnn_int8_uniform_desc),
                            checked = appState.upscaleNcnnInt8Uniform,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_int8_quantized)
                                updateAppState { state -> state.copy(upscaleNcnnInt8Uniform = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Uniform,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int16_packed),
                            summary = stringResource(R.string.ncnn_int16_packed_desc),
                            checked = appState.upscaleNcnnInt16Packed,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_int8_quantized)
                                updateAppState { state -> state.copy(upscaleNcnnInt16Packed = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int16Packed,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int16_storage),
                            summary = stringResource(R.string.ncnn_int16_storage_desc),
                            checked = appState.upscaleNcnnInt16Storage,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_int8_quantized)
                                updateAppState { state -> state.copy(upscaleNcnnInt16Storage = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int16Storage,
                        )
                    }
                }
                item(key = "ncnnConv") {
                    SmallTitle(stringResource(R.string.ncnn_group_conv))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_winograd),
                            summary = stringResource(R.string.ncnn_winograd_desc),
                            checked = appState.upscaleNcnnWinograd,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnWinograd = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_sgemm),
                            summary = stringResource(R.string.ncnn_sgemm_desc),
                            checked = appState.upscaleNcnnSgemm,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnSgemm = it) } },
                        )
                        SwitchPreference(
                            title = "Winograd 2×3",
                            summary = stringResource(R.string.ncnn_winograd23),
                            checked = appState.upscaleNcnnWinograd23,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_winograd_branch)
                                updateAppState { state -> state.copy(upscaleNcnnWinograd23 = on) }
                            },
                            enabled = appState.upscaleNcnnWinograd,
                        )
                        SwitchPreference(
                            title = "Winograd 4×3",
                            summary = stringResource(R.string.ncnn_winograd43),
                            checked = appState.upscaleNcnnWinograd43,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_winograd_branch)
                                updateAppState { state -> state.copy(upscaleNcnnWinograd43 = on) }
                            },
                            enabled = appState.upscaleNcnnWinograd,
                        )
                        SwitchPreference(
                            title = "Winograd 6×3",
                            summary = stringResource(R.string.ncnn_winograd63),
                            checked = appState.upscaleNcnnWinograd63,
                            onCheckedChange = { on ->
                                if (on) showNoticeOnce(R.string.notice_winograd_branch)
                                updateAppState { state -> state.copy(upscaleNcnnWinograd63 = on) }
                            },
                            enabled = appState.upscaleNcnnWinograd,
                        )
                    }
                }
                item(key = "ncnnMemory") {
                    SmallTitle(stringResource(R.string.ncnn_group_memory))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_packing_layout),
                            summary = stringResource(R.string.ncnn_packing_layout_desc),
                            checked = appState.upscaleNcnnPackingLayout,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnPackingLayout = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_tensor_storage),
                            summary = stringResource(R.string.ncnn_tensor_storage_desc),
                            checked = appState.upscaleNcnnTensorStorage,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnTensorStorage = it) } },
                            enabled = appState.upscaleVulkan,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_local_pool_allocator),
                            summary = stringResource(R.string.ncnn_local_pool_allocator_desc),
                            checked = appState.upscaleNcnnLocalPoolAllocator,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnLocalPoolAllocator = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_mapped_model_loading),
                            summary = stringResource(R.string.ncnn_mapped_model_loading_desc),
                            checked = appState.upscaleNcnnMappedModelLoading,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnMappedModelLoading = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_lightmode),
                            summary = stringResource(R.string.ncnn_lightmode_desc),
                            checked = appState.upscaleNcnnLightmode,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnLightmode = it) } },
                        )
                    }
                }
                item(key = "ncnnTiling") {
                    SmallTitle(stringResource(R.string.ncnn_group_tiling))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.ncnn_tile_size),
                            summary = stringResource(R.string.ncnn_tile_size_desc),
                            items = UpscaleTileSizeOptions,
                            selectedIndex = UpscaleTileValues.indexOf(appState.upscaleNcnnTileSize).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                showNoticeOnce(R.string.notice_tiling_upscale)
                                updateAppState { state ->
                                    state.copy(
                                        upscaleNcnnTileSize = UpscaleTileValues.getOrElse(index) { state.upscaleNcnnTileSize },
                                    )
                                }
                            },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.ncnn_tile_overlap),
                            summary = stringResource(R.string.ncnn_tile_overlap_desc),
                            items = UpscaleTileOverlapOptions,
                            selectedIndex = UpscaleTileOverlapValues.indexOf(appState.upscaleNcnnTileOverlap).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                showNoticeOnce(R.string.notice_tiling_upscale)
                                updateAppState { state ->
                                    state.copy(
                                        upscaleNcnnTileOverlap = UpscaleTileOverlapValues.getOrElse(index) { state.upscaleNcnnTileOverlap },
                                    )
                                }
                            },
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
            EngineNoticeDialog(
                show = showNotice,
                onDismiss = { showNotice = false },
                title = stringResource(R.string.engine_notice_title),
                message = stringResource(noticeRes),
                confirm = stringResource(R.string.engine_notice_confirm),
                backdrop = backdrop,
            )
        }
    }
}

private const val UnavailableValue = "—"

private fun formatSize(bytes: Int): String = when {
    bytes <= 0 -> UnavailableValue
    bytes >= 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
    else -> "${bytes / 1024} KB"
}
