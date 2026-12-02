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
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalAppState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.upscale.NcnnUpscaler
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R

@Composable
fun NcnnDeviceInfoPage(
    padding: PaddingValues,
) {
    val appState = LocalAppState.current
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
    var gpuDetails by remember { mutableStateOf(NcnnUpscaler.GpuDetails()) }
    var cpuCores by remember { mutableStateOf(NcnnUpscaler.CpuCores(0, 0, 0)) }
    var cpuCaches by remember { mutableStateOf(NcnnUpscaler.CpuCaches(0, 0)) }

    LaunchedEffect(Unit) {
        gpuDevices = withContext(Dispatchers.IO) { NcnnUpscaler.gpuDevices() }
        cpuCores = withContext(Dispatchers.IO) { NcnnUpscaler.cpuCores() }
        cpuCaches = withContext(Dispatchers.IO) { NcnnUpscaler.cpuCaches() }
    }

    LaunchedEffect(appState.upscaleNcnnGpuDevice) {
        val index = if (appState.upscaleNcnnGpuDevice >= 0) appState.upscaleNcnnGpuDevice else 0
        gpuDetails = withContext(Dispatchers.IO) { NcnnUpscaler.gpuDetails(index) }
    }

    val deviceName = gpuDevices.getOrNull(appState.upscaleNcnnGpuDevice.coerceAtLeast(0)).orEmpty()
    val coresSummary = if (cpuCores.total > 0) {
        stringResource(R.string.ncnn_cpu_cores, cpuCores.total, cpuCores.big, cpuCores.little)
    } else {
        UnavailableValue
    }
    val cacheSummary = stringResource(
        R.string.ncnn_cpu_cache_desc,
        formatSize(cpuCaches.level2),
        formatSize(cpuCaches.level3),
    )

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = stringResource(R.string.ncnn_device_info),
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
                item(key = "deviceGpu") {
                    SmallTitle(stringResource(R.string.ncnn_group_gpu_info))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            title = stringResource(R.string.ncnn_gpu_device_name),
                            summary = deviceName.ifEmpty { UnavailableValue },
                        )
                        BasicComponent(
                            title = stringResource(R.string.ncnn_gpu_api),
                            summary = gpuDetails.apiVersion.ifEmpty { UnavailableValue },
                        )
                        BasicComponent(
                            title = stringResource(R.string.ncnn_gpu_workgroup),
                            summary = if (gpuDetails.workgroupSize > 0) {
                                gpuDetails.workgroupSize.toString()
                            } else {
                                UnavailableValue
                            },
                        )
                        BasicComponent(
                            title = stringResource(R.string.ncnn_gpu_shared_memory),
                            summary = formatSize(gpuDetails.sharedMemory),
                        )
                    }
                }
                item(key = "deviceCpu") {
                    SmallTitle(stringResource(R.string.ncnn_group_cpu_info))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            title = stringResource(R.string.ncnn_cpu_cores_title),
                            summary = coresSummary,
                        )
                        BasicComponent(
                            title = stringResource(R.string.ncnn_cpu_cache),
                            summary = cacheSummary,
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

private const val UnavailableValue = "—"

private fun formatSize(bytes: Int): String = when {
    bytes <= 0 -> UnavailableValue
    bytes >= 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
    else -> "${bytes / 1024} KB"
}
