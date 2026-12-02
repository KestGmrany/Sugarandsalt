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
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalAppState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateAppState
import westgerani.kestgmrany.sugarandsalt.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.component.HelpActionIcon
import westgerani.kestgmrany.sugarandsalt.ui.component.NoticeTipCard
import westgerani.kestgmrany.sugarandsalt.ui.component.RiskPromptDialog
import westgerani.kestgmrany.sugarandsalt.ui.component.rememberRiskPrompt
import westgerani.kestgmrany.sugarandsalt.upscale.NnapiProbe
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleBackend
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R

@Composable
fun OnnxSettingsPage(
    padding: PaddingValues,
) {
    val appState = LocalAppState.current
    val updateAppState = LocalUpdateAppState.current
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

    val noticeLines = listOf(
        stringResource(R.string.notice_backend_xnnpack),
        stringResource(R.string.notice_tiling_upscale),
    )
    val nnapiAvailable = remember { NnapiProbe.hasAccelerator() }
    val backendOptions = remember(nnapiAvailable) {
        UpscaleBackendOptions.filterIndexed { index, _ ->
            index != UpscaleBackend.Nnapi.ordinal || nnapiAvailable
        }
    }
    val spinDurationItems = listOf(stringResource(R.string.common_unset)) +
        UpscaleSpinDurationValues.drop(1).map { stringResource(R.string.onnx_spin_us, it) }
    val spinBackoffItems = listOf(stringResource(R.string.common_unset)) +
        UpscaleSpinBackoffValues.drop(1).map { it.toString() }
    val dynamicBlockItems = listOf(stringResource(R.string.common_off)) +
        UpscaleDynamicBlockValues.drop(1).map { it.toString() }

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
                    actions = {
                        HelpActionIcon(onClick = {})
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
                item(key = "onnxNotice") {
                    NoticeTipCard(noticeLines.joinToString("\n") { "· $it" })
                }
                item(key = "onnxBackend") {
                    SmallTitle(stringResource(R.string.onnx_group_backend))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_backend),
                            summary = stringResource(R.string.onnx_backend_desc),
                            items = backendOptions,
                            selectedIndex = backendOptions
                                .indexOf(UpscaleBackendOptions.getOrElse(appState.upscaleBackend) { "CPU" })
                                .coerceAtLeast(0),
                            onSelectedIndexChange = { position ->
                                val index = UpscaleBackendOptions
                                    .indexOf(backendOptions.getOrElse(position) { "CPU" })
                                    .coerceAtLeast(0)
                                when (index) {
                                    UpscaleBackend.Xnnpack.ordinal -> risk.request(
                                        R.string.risk_backend_xnnpack_title,
                                        R.string.risk_backend_xnnpack_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleBackend = index) }
                                    }
                                    UpscaleBackend.Nnapi.ordinal -> risk.request(
                                        R.string.risk_backend_nnapi_title,
                                        R.string.risk_backend_nnapi_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleBackend = index) }
                                    }
                                    else -> updateAppState { state -> state.copy(upscaleBackend = index) }
                                }
                            },
                        )
                        AnimatedVisibility(visible = appState.upscaleBackend == 1) {
                            AdaptiveDropdownPreference(
                                backdrop = backdrop,
                                title = stringResource(R.string.onnx_xnnpack_threads),
                                summary = stringResource(R.string.onnx_xnnpack_threads_desc),
                                items = UpscaleThreadValues.map { stringResource(R.string.engine_threads_format, it) },
                                selectedIndex = appState.upscaleXnnpackThreads,
                                onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleXnnpackThreads = it) } },
                            )
                        }
                        AnimatedVisibility(visible = appState.upscaleBackend == 2) {
                            Column {
                                SwitchPreference(
                                    title = stringResource(R.string.onnx_nnapi_fp16),
                                    summary = stringResource(R.string.onnx_nnapi_fp16_desc),
                                    checked = appState.upscaleNnapiFp16,
                                    onCheckedChange = { updateAppState { state -> state.copy(upscaleNnapiFp16 = it) } },
                                )
                                SwitchPreference(
                                    title = stringResource(R.string.onnx_nnapi_nchw),
                                    summary = stringResource(R.string.onnx_nnapi_nchw_desc),
                                    checked = appState.upscaleNnapiNchw,
                                    onCheckedChange = { updateAppState { state -> state.copy(upscaleNnapiNchw = it) } },
                                )
                                SwitchPreference(
                                    title = stringResource(R.string.onnx_nnapi_cpu_disabled),
                                    summary = stringResource(R.string.onnx_nnapi_cpu_disabled_desc),
                                    checked = appState.upscaleNnapiCpuDisabled,
                                    onCheckedChange = { on ->
                                        if (on) {
                                            risk.request(
                                                R.string.risk_nnapi_cpu_disabled_title,
                                                R.string.risk_nnapi_cpu_disabled_desc,
                                            ) {
                                                updateAppState { state -> state.copy(upscaleNnapiCpuDisabled = true) }
                                            }
                                        } else {
                                            updateAppState { state -> state.copy(upscaleNnapiCpuDisabled = false) }
                                        }
                                    },
                                    enabled = !appState.upscaleNnapiCpuOnly,
                                )
                                SwitchPreference(
                                    title = stringResource(R.string.onnx_nnapi_cpu_only),
                                    summary = stringResource(R.string.onnx_nnapi_cpu_only_desc),
                                    checked = appState.upscaleNnapiCpuOnly,
                                    onCheckedChange = { updateAppState { state -> state.copy(upscaleNnapiCpuOnly = it) } },
                                )
                            }
                        }
                    }
                }
                item(key = "onnxThreads") {
                    SmallTitle(stringResource(R.string.onnx_group_threads))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_intra_op_threads),
                            summary = stringResource(R.string.onnx_intra_op_threads_desc),
                            items = UpscaleThreadValues.map { stringResource(R.string.engine_threads_format, it) },
                            selectedIndex = appState.upscaleIntraOpThreads,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleIntraOpThreads = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_inter_op_threads),
                            summary = stringResource(R.string.onnx_inter_op_threads_desc),
                            items = UpscaleInterOpValues.map { stringResource(R.string.engine_threads_format, it) },
                            selectedIndex = appState.upscaleInterOpThreads,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleInterOpThreads = it) } },
                            enabled = appState.upscaleExecutionMode != 0,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_intra_spinning),
                            summary = stringResource(R.string.onnx_intra_spinning_desc),
                            checked = appState.upscaleIntraOpSpinning,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleIntraOpSpinning = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_inter_spinning),
                            summary = stringResource(R.string.onnx_inter_spinning_desc),
                            checked = appState.upscaleInterOpSpinning,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleInterOpSpinning = it) } },
                            enabled = appState.upscaleExecutionMode != 0,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_disable_per_session_threads),
                            summary = stringResource(R.string.onnx_disable_per_session_threads_desc),
                            checked = appState.upscaleDisablePerSessionThreads,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDisablePerSessionThreads = it) } },
                        )
                    }
                }
                item(key = "onnxSpin") {
                    SmallTitle(stringResource(R.string.onnx_group_spin))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_spin_intra_duration),
                            summary = stringResource(R.string.onnx_spin_intra_duration_desc),
                            items = spinDurationItems,
                            selectedIndex = UpscaleSpinDurationValues
                                .indexOf(appState.upscaleIntraSpinDuration).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleIntraSpinDuration = UpscaleSpinDurationValues
                                            .getOrElse(index) { state.upscaleIntraSpinDuration },
                                    )
                                }
                            },
                            enabled = appState.upscaleIntraOpSpinning,
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_spin_inter_duration),
                            summary = stringResource(R.string.onnx_spin_inter_duration_desc),
                            items = spinDurationItems,
                            selectedIndex = UpscaleSpinDurationValues
                                .indexOf(appState.upscaleInterSpinDuration).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleInterSpinDuration = UpscaleSpinDurationValues
                                            .getOrElse(index) { state.upscaleInterSpinDuration },
                                    )
                                }
                            },
                            enabled = appState.upscaleInterOpSpinning && appState.upscaleExecutionMode != 0,
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_spin_intra_backoff),
                            summary = stringResource(R.string.onnx_spin_intra_backoff_desc),
                            items = spinBackoffItems,
                            selectedIndex = UpscaleSpinBackoffValues
                                .indexOf(appState.upscaleIntraSpinBackoff).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleIntraSpinBackoff = UpscaleSpinBackoffValues
                                            .getOrElse(index) { state.upscaleIntraSpinBackoff },
                                    )
                                }
                            },
                            enabled = appState.upscaleIntraOpSpinning,
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_spin_inter_backoff),
                            summary = stringResource(R.string.onnx_spin_inter_backoff_desc),
                            items = spinBackoffItems,
                            selectedIndex = UpscaleSpinBackoffValues
                                .indexOf(appState.upscaleInterSpinBackoff).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleInterSpinBackoff = UpscaleSpinBackoffValues
                                            .getOrElse(index) { state.upscaleInterSpinBackoff },
                                    )
                                }
                            },
                            enabled = appState.upscaleInterOpSpinning && appState.upscaleExecutionMode != 0,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_force_spinning_stop),
                            summary = stringResource(R.string.onnx_force_spinning_stop_desc),
                            checked = appState.upscaleForceSpinningStop,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleForceSpinningStop = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_dynamic_block_base),
                            summary = stringResource(R.string.onnx_dynamic_block_base_desc),
                            items = dynamicBlockItems,
                            selectedIndex = UpscaleDynamicBlockValues
                                .indexOf(appState.upscaleDynamicBlockBase).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleDynamicBlockBase = UpscaleDynamicBlockValues
                                            .getOrElse(index) { state.upscaleDynamicBlockBase },
                                    )
                                }
                            },
                        )
                    }
                }
                item(key = "onnxGraph") {
                    SmallTitle(stringResource(R.string.onnx_group_graph))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_graph_opt),
                            summary = stringResource(R.string.onnx_graph_opt_desc),
                            items = UpscaleGraphOptOptions.map { stringResource(it) },
                            selectedIndex = appState.upscaleGraphOptLevel,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleGraphOptLevel = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_execution_mode),
                            summary = stringResource(R.string.onnx_execution_mode_desc),
                            items = UpscaleExecutionModeOptions.map { stringResource(it) },
                            selectedIndex = appState.upscaleExecutionMode,
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleExecutionMode = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_deterministic),
                            summary = stringResource(R.string.onnx_deterministic_desc),
                            checked = appState.upscaleDeterministic,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDeterministic = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_disable_prepacking),
                            summary = stringResource(R.string.onnx_disable_prepacking_desc),
                            checked = appState.upscaleDisablePrepacking,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDisablePrepacking = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_disable_cpu_ep_fallback),
                            summary = stringResource(R.string.onnx_disable_cpu_ep_fallback_desc),
                            checked = appState.upscaleDisableCpuEpFallback,
                            onCheckedChange = { on ->
                                if (on) {
                                    risk.request(
                                        R.string.risk_cpu_fallback_title,
                                        R.string.risk_cpu_fallback_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleDisableCpuEpFallback = true) }
                                    }
                                } else {
                                    updateAppState { state -> state.copy(upscaleDisableCpuEpFallback = false) }
                                }
                            },
                            enabled = appState.upscaleBackend != UpscaleBackend.Cpu.ordinal,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_gelu_approximation),
                            summary = stringResource(R.string.onnx_gelu_approximation_desc),
                            checked = appState.upscaleGeluApproximation,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleGeluApproximation = it) } },
                            enabled = appState.upscaleGraphOptLevel != 0,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_cast_chain_elimination),
                            summary = stringResource(R.string.onnx_cast_chain_elimination_desc),
                            checked = appState.upscaleCastChainElimination,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleCastChainElimination = it) } },
                            enabled = appState.upscaleGraphOptLevel != 0,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_prepack_parallel),
                            summary = stringResource(R.string.onnx_prepack_parallel_desc),
                            checked = appState.upscalePrepackParallel,
                            onCheckedChange = { updateAppState { state -> state.copy(upscalePrepackParallel = it) } },
                            enabled = appState.upscaleIntraOpThreads > 0,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_device_allocator_initializers),
                            summary = stringResource(R.string.onnx_device_allocator_initializers_desc),
                            checked = appState.upscaleDeviceAllocatorInitializers,
                            onCheckedChange = {
                                updateAppState { state -> state.copy(upscaleDeviceAllocatorInitializers = it) }
                            },
                        )
                    }
                }
                item(key = "onnxMemory") {
                    SmallTitle(stringResource(R.string.onnx_group_memory))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.onnx_cpu_mem_arena),
                            summary = stringResource(R.string.onnx_cpu_mem_arena_desc),
                            checked = appState.upscaleCpuMemArena,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleCpuMemArena = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_mem_pattern),
                            summary = stringResource(R.string.onnx_mem_pattern_desc),
                            checked = appState.upscaleMemoryPattern,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleMemoryPattern = it) } },
                        )
                    }
                }
                item(key = "onnxQuantGraph") {
                    SmallTitle(stringResource(R.string.onnx_group_quant_graph))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.onnx_quant_qdq_cleanup),
                            summary = stringResource(R.string.onnx_quant_qdq_cleanup_desc),
                            checked = appState.upscaleQuantQdqCleanup,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleQuantQdqCleanup = it) } },
                            enabled = !appState.upscaleDisableQuantQdq,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_disable_quant_qdq),
                            summary = stringResource(R.string.onnx_disable_quant_qdq_desc),
                            checked = appState.upscaleDisableQuantQdq,
                            onCheckedChange = { on ->
                                if (on) {
                                    risk.request(
                                        R.string.risk_disable_qdq_title,
                                        R.string.risk_disable_qdq_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleDisableQuantQdq = true) }
                                    }
                                } else {
                                    updateAppState { state -> state.copy(upscaleDisableQuantQdq = false) }
                                }
                            },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_disable_double_qdq),
                            summary = stringResource(R.string.onnx_disable_double_qdq_desc),
                            checked = appState.upscaleDisableDoubleQdq,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDisableDoubleQdq = it) } },
                            enabled = !appState.upscaleDisableQuantQdq,
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_disable_qdq_constant_folding),
                            summary = stringResource(R.string.onnx_disable_qdq_constant_folding_desc),
                            checked = appState.upscaleDisableQdqConstantFolding,
                            onCheckedChange = {
                                updateAppState { state -> state.copy(upscaleDisableQdqConstantFolding = it) }
                            },
                            enabled = !appState.upscaleDisableQuantQdq,
                        )
                    }
                }
                item(key = "onnxMath") {
                    SmallTitle(stringResource(R.string.onnx_group_math))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.onnx_denormal_as_zero),
                            summary = stringResource(R.string.onnx_denormal_as_zero_desc),
                            checked = appState.upscaleDenormalAsZero,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleDenormalAsZero = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_mlas_bf16),
                            summary = stringResource(R.string.onnx_mlas_bf16_desc),
                            checked = appState.upscaleMlasBf16Gemm,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleMlasBf16Gemm = it) } },
                        )
                    }
                }
                item(key = "onnxDiagnostics") {
                    SmallTitle(stringResource(R.string.onnx_group_diagnostics))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_log_level),
                            summary = stringResource(R.string.onnx_log_level_desc),
                            items = UpscaleLogLevelOptions,
                            selectedIndex = appState.upscaleLogLevel
                                .coerceIn(0, UpscaleLogLevelOptions.lastIndex),
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleLogLevel = it) } },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_log_verbosity),
                            summary = stringResource(R.string.onnx_log_verbosity_desc),
                            items = UpscaleLogVerbosityOptions,
                            selectedIndex = appState.upscaleLogVerbosity
                                .coerceIn(0, UpscaleLogVerbosityOptions.lastIndex),
                            onSelectedIndexChange = { updateAppState { state -> state.copy(upscaleLogVerbosity = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_profiling_title),
                            summary = stringResource(R.string.onnx_profiling),
                            checked = appState.upscaleProfiling,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleProfiling = it) } },
                        )
                    }
                }
                item(key = "onnxTiling") {
                    SmallTitle(stringResource(R.string.onnx_group_tiling))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_tile_size),
                            summary = stringResource(R.string.onnx_tile_size_desc),
                            items = UpscaleTileSizeOptions,
                            selectedIndex = UpscaleTileValues.indexOf(appState.upscaleTileSize).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                val value = UpscaleTileValues.getOrElse(index) { appState.upscaleTileSize }
                                when {
                                    value >= 1024 -> risk.request(
                                        R.string.risk_tile_1024_title,
                                        R.string.risk_tile_1024_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleTileSize = value) }
                                    }
                                    value >= 768 -> risk.request(
                                        R.string.risk_tile_768_title,
                                        R.string.risk_tile_768_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleTileSize = value) }
                                    }
                                    value >= 512 -> risk.request(
                                        R.string.risk_tile_512_title,
                                        R.string.risk_tile_512_desc,
                                    ) {
                                        updateAppState { state -> state.copy(upscaleTileSize = value) }
                                    }
                                    else -> updateAppState { state -> state.copy(upscaleTileSize = value) }
                                }
                            },
                        )
                        AdaptiveDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.onnx_tile_overlap),
                            summary = stringResource(R.string.onnx_tile_overlap_desc),
                            items = UpscaleTileOverlapOptions,
                            selectedIndex = UpscaleTileOverlapValues.indexOf(appState.upscaleTileOverlap).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                updateAppState { state ->
                                    state.copy(
                                        upscaleTileOverlap = UpscaleTileOverlapValues.getOrElse(index) { state.upscaleTileOverlap },
                                    )
                                }
                            },
                        )
                    }
                }
                item(key = "onnxModel") {
                    SmallTitle(stringResource(R.string.onnx_group_model))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.onnx_model_settings),
                            summary = stringResource(R.string.onnx_model_settings_desc),
                            onClick = { navigator.push(Route.OnnxModelSettings) },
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
