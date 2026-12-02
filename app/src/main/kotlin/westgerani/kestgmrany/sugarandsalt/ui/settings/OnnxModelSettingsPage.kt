@file:OptIn(ExperimentalScrollBarApi::class)

package westgerani.kestgmrany.sugarandsalt.ui.settings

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
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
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
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R

@Composable
fun OnnxModelSettingsPage(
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
                    title = stringResource(R.string.onnx_model_settings),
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
                item(key = "onnxModelTip") {
                    MiuixTipCard(stringResource(R.string.onnx_model_bytes_info))
                }
                item(key = "onnxModelBytes") {
                    SmallTitle(stringResource(R.string.onnx_group_model_bytes))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.onnx_model_bytes_directly),
                            summary = stringResource(R.string.onnx_model_bytes_directly_desc),
                            checked = appState.upscaleModelBytesDirectly,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleModelBytesDirectly = it) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.onnx_model_bytes_for_initializers),
                            summary = stringResource(R.string.onnx_model_bytes_for_initializers_desc),
                            checked = appState.upscaleModelBytesForInitializers,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleModelBytesForInitializers = it) } },
                            enabled = appState.upscaleModelBytesDirectly,
                        )
                    }
                }
                item(key = "onnxOptimizedModel") {
                    SmallTitle(stringResource(R.string.onnx_group_optimized))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.onnx_optimized_model),
                            summary = stringResource(R.string.onnx_optimized_model_desc),
                            checked = appState.upscaleOptimizedModel,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleOptimizedModel = it) } },
                        )
                    }
                }
                item(key = "onnxRuntimeMemory") {
                    SmallTitle(stringResource(R.string.onnx_group_memory))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.onnx_use_env_allocators),
                            summary = stringResource(R.string.onnx_use_env_allocators_desc) + " · " +
                                stringResource(R.string.onnx_env_allocators_pending),
                            checked = appState.upscaleUseEnvAllocators,
                            onCheckedChange = { updateAppState { state -> state.copy(upscaleUseEnvAllocators = it) } },
                            enabled = false,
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
private fun MiuixTipCard(text: String) {
    Card(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
            contentColor = MiuixTheme.colorScheme.onSurface,
        ),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}
