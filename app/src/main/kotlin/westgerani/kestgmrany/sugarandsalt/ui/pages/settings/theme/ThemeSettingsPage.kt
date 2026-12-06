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

package westgerani.kestgmrany.sugarandsalt.ui.pages.settings.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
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
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.LocalUpdateState
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
import androidx.compose.ui.res.stringResource
import westgerani.kestgmrany.sugarandsalt.R

private val ThemeModeRes = listOf(R.string.theme_follow_system, R.string.theme_light, R.string.theme_dark)
private val NavTransitionStyleOptions = listOf("Miuix", "AOSP")

@Composable
fun ThemeSettingsPage(
    padding: PaddingValues,
) {
    val isWideScreen = LocalIsWideScreen.current
    val navigator = LocalNavigator.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                AdaptiveTopAppBar(
                    title = stringResource(R.string.settings_theme),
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
                )
            }
        },
    ) { innerPadding ->
        ThemeSettingsContent(
            padding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding(),
            ),
            topAppBarScrollBehavior = topAppBarScrollBehavior,
            lazyListState = lazyListState,
            backdrop = backdrop,
        )
    }
}

@Composable
private fun ThemeSettingsContent(
    padding: PaddingValues,
    topAppBarScrollBehavior: ScrollBehavior,
    lazyListState: LazyListState,
    backdrop: LayerBackdrop?,
) {
    val appState = LocalState.current
    val isWideScreen = LocalIsWideScreen.current
    val updateAppState = LocalUpdateState.current

    val contentPadding = pageContentPadding(padding, padding)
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
            item(key = "themeAppearance") {
                SmallTitle(stringResource(R.string.theme_appearance))
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                ) {
                    AdaptiveDropdownPreference(
                        backdrop = backdrop,
                        title = stringResource(R.string.theme_mode),
                        items = ThemeModeRes.map { stringResource(it) },
                        selectedIndex = appState.colorMode.coerceIn(0, 2),
                        onSelectedIndexChange = { updateAppState { state -> state.copy(colorMode = it) } },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.theme_blur),
                        checked = appState.blurEnabled,
                        onCheckedChange = { updateAppState { state -> state.copy(blurEnabled = it) } },
                    )
                }
            }
            item(key = "themeNavigation") {
                SmallTitle(stringResource(R.string.theme_navigation))
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                ) {
                    AdaptiveDropdownPreference(
                        backdrop = backdrop,
                        title = stringResource(R.string.theme_nav_style),
                        items = NavTransitionStyleOptions,
                        selectedIndex = appState.navTransitionStyle,
                        onSelectedIndexChange = { updateAppState { state -> state.copy(navTransitionStyle = it) } },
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
