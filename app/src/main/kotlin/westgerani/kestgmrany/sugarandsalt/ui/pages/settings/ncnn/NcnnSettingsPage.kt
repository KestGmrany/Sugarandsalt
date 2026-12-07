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

@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.pages.settings.ncnn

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
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateState
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnUpscaler
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.component.RiskPromptDialog
import westgerani.kestgmrany.sugarandsalt.ui.component.rememberRiskPrompt
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleOpenmpOptions
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleThreadValues
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleTileOverlapOptions
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleTileOverlapValues
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleTileSizeOptions
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.UpscaleTileValues

@Composable
fun NcnnSettingsPage(
    padding: PaddingValues,
) {
    val appState = LocalState.current
    val updateAppState = LocalUpdateState.current
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val risk = rememberRiskPrompt()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }
    var gpuDevices by remember { mutableStateOf<List<String>>(emptyList()) }
    var gpuCapabilities by remember { mutableStateOf(NcnnUpscaler.GpuCapabilities()) }

    LaunchedEffect(Unit) {
        gpuDevices = withContext(Dispatchers.IO) { NcnnUpscaler.gpuDevices() }
    }

    LaunchedEffect(appState.upscaleNcnnGpuDevice) {
        val index = if (appState.upscaleNcnnGpuDevice >= 0) appState.upscaleNcnnGpuDevice else 0
        gpuCapabilities = withContext(Dispatchers.IO) { NcnnUpscaler.gpuCapabilities(index) }
    }

    val gpuAutoLabel = stringResource(R.string.ncnn_gpu_auto)
    val gpuDeviceItems = remember(gpuDevices, gpuAutoLabel) { listOf(gpuAutoLabel) + gpuDevices }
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
                                updateAppState { state -> state.copy(upscaleVulkan = on) }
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
                item(key = "ncnnDeviceSupport") {
                    SmallTitle(stringResource(R.string.ncnn_group_device))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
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
                            title = stringResource(R.string.ncnn_cooperative_matrix),
                            summary = stringResource(R.string.ncnn_cooperative_matrix_desc),
                            checked = appState.upscaleNcnnCooperativeMatrix,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnCooperativeMatrix = it) } },
                            enabled = appState.upscaleVulkan && gpuCapabilities.cooperativeMatrix,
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
                            summary = stringResource(R.string.ncnn_threads_desc),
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
                                when (index) {
                                    1 -> risk.request(
                                        R.string.risk_cluster_little_title,
                                        R.string.risk_cluster_little_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnCpuPowersave = index) }
                                    }
                                    2 -> risk.request(
                                        R.string.risk_cluster_big_title,
                                        R.string.risk_cluster_big_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnCpuPowersave = index) }
                                    }
                                    else -> updateAppState { state -> state.copy(upscaleNcnnCpuPowersave = index) }
                                }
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
                            enabled = appState.upscaleVulkan && gpuCapabilities.fp16Storage,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_fp16_arithmetic),
                            summary = stringResource(R.string.ncnn_fp16_arithmetic_desc),
                            checked = appState.upscaleNcnnFp16Arithmetic,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleNcnnFp16Arithmetic = it) } },
                            enabled = appState.upscaleVulkan && gpuCapabilities.fp16Arithmetic,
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
                                if (on) {
                                    risk.request(
                                        R.string.risk_int8_inference_title,
                                        R.string.risk_int8_inference_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnInt8Inference = true) }
                                    }
                                } else {
                                    updateAppState { state -> state.copy(upscaleNcnnInt8Inference = false) }
                                }
                            },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_storage),
                            summary = stringResource(R.string.ncnn_int8_storage_desc),
                            checked = appState.upscaleNcnnInt8Storage,
                            onCheckedChange = { on ->
                                if (on) {
                                    risk.request(
                                        R.string.risk_int8_storage_title,
                                        R.string.risk_int8_storage_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnInt8Storage = true) }
                                    }
                                } else {
                                    updateAppState { state -> state.copy(upscaleNcnnInt8Storage = false) }
                                }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Storage,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_packed),
                            summary = stringResource(R.string.ncnn_int8_packed_desc),
                            checked = appState.upscaleNcnnInt8Packed,
                            onCheckedChange = { on ->
                                updateAppState { state -> state.copy(upscaleNcnnInt8Packed = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Packed,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_arithmetic),
                            summary = stringResource(R.string.ncnn_int8_arithmetic_desc),
                            checked = appState.upscaleNcnnInt8Arithmetic,
                            onCheckedChange = { on ->
                                updateAppState { state -> state.copy(upscaleNcnnInt8Arithmetic = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Arithmetic,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int8_uniform),
                            summary = stringResource(R.string.ncnn_int8_uniform_desc),
                            checked = appState.upscaleNcnnInt8Uniform,
                            onCheckedChange = { on ->
                                updateAppState { state -> state.copy(upscaleNcnnInt8Uniform = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int8Uniform,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int16_packed),
                            summary = stringResource(R.string.ncnn_int16_packed_desc),
                            checked = appState.upscaleNcnnInt16Packed,
                            onCheckedChange = { on ->
                                updateAppState { state -> state.copy(upscaleNcnnInt16Packed = on) }
                            },
                            enabled = appState.upscaleVulkan && gpuCapabilities.int16Packed,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_int16_storage),
                            summary = stringResource(R.string.ncnn_int16_storage_desc),
                            checked = appState.upscaleNcnnInt16Storage,
                            onCheckedChange = { on ->
                                if (on) {
                                    risk.request(
                                        R.string.risk_int16_storage_title,
                                        R.string.risk_int16_storage_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnInt16Storage = true) }
                                    }
                                } else {
                                    updateAppState { state -> state.copy(upscaleNcnnInt16Storage = false) }
                                }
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
                            title = "F(2×2, 3×3)",
                            summary = stringResource(R.string.ncnn_winograd23),
                            checked = appState.upscaleNcnnWinograd23,
                            onCheckedChange = { on ->
                                updateAppState { state -> state.copy(upscaleNcnnWinograd23 = on) }
                            },
                            enabled = appState.upscaleNcnnWinograd,
                        )
                        SwitchPreference(
                            title = "F(4×4, 3×3)",
                            summary = stringResource(R.string.ncnn_winograd43),
                            checked = appState.upscaleNcnnWinograd43,
                            onCheckedChange = { on ->
                                updateAppState { state -> state.copy(upscaleNcnnWinograd43 = on) }
                            },
                            enabled = appState.upscaleNcnnWinograd,
                        )
                        SwitchPreference(
                            title = "F(6×6, 3×3)",
                            summary = stringResource(R.string.ncnn_winograd63),
                            checked = appState.upscaleNcnnWinograd63,
                            onCheckedChange = { on ->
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
                            enabled = false,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.ncnn_lightmode),
                            summary = stringResource(R.string.ncnn_lightmode_desc),
                            checked = appState.upscaleNcnnLightmode,
                            onCheckedChange = { on ->
                                if (on) {
                                    risk.request(
                                        R.string.risk_lightmode_title,
                                        R.string.risk_lightmode_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnLightmode = true) }
                                    }
                                } else {
                                    updateAppState { state -> state.copy(upscaleNcnnLightmode = false) }
                                }
                            },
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
                                val value = UpscaleTileValues.getOrElse(index) { appState.upscaleNcnnTileSize }
                                when {
                                    value >= 1024 -> risk.request(
                                        R.string.risk_tile_1024_title,
                                        R.string.risk_tile_1024_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnTileSize = value) }
                                    }
                                    value >= 768 -> risk.request(
                                        R.string.risk_tile_768_title,
                                        R.string.risk_tile_768_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnTileSize = value) }
                                    }
                                    value >= 512 -> risk.request(
                                        R.string.risk_tile_512_title,
                                        R.string.risk_tile_512_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleNcnnTileSize = value) }
                                    }
                                    else -> updateAppState { state -> state.copy(upscaleNcnnTileSize = value) }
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
            RiskPromptDialog(state = risk, backdrop = backdrop)
        }
    }
}
