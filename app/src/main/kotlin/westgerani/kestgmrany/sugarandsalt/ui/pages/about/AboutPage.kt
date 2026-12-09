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

package westgerani.kestgmrany.sugarandsalt.ui.pages.about

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop

private const val REPO_URL = "https://github.com/KestGmrany/Sugarandsalt"

@Composable
fun AboutPage(
    padding: PaddingValues,
) {
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val navigator = LocalNavigator.current
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }

    val scrollProgress by remember {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f

                else -> {
                    val first = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }
                    if (first != null && first.size > 0) {
                        (lazyListState.firstVisibleItemScrollOffset.toFloat() / first.size).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                }
            }
        }
    }

    val backdrop = rememberBlurBackdrop()
    val barBackdrop = if (backdrop != null) rememberLayerBackdrop() else null
    val collapsed by remember { derivedStateOf { scrollProgress == 1f } }
    val blurActive by remember(backdrop) { derivedStateOf { backdrop != null && scrollProgress == 1f } }

    Scaffold(
        topBar = {
            val barColor = if (blurActive) {
                Color.Transparent
            } else {
                if (collapsed) MiuixTheme.colorScheme.surface else Color.Transparent
            }
            val titleAlpha = { ((scrollProgress - 0.35f) / 0.65f).coerceIn(0f, 1f) }
            val titleColor = MiuixTheme.colorScheme.onSurface
            Box(modifier = if (barBackdrop != null) Modifier.layerBackdrop(barBackdrop) else Modifier) {
                BlurredBar(backdrop, blurActive) {
                    AdaptiveTopAppBar(
                        title = stringResource(R.string.settings_about),
                        showTopAppBar = true,
                        isWideScreen = LocalIsWideScreen.current,
                        expandable = false,
                        scrollBehavior = topAppBarScrollBehavior,
                        isContentScrolled = contentUnderTopBar,
                        color = barColor,
                        titleColor = titleColor,
                        titleAlpha = titleAlpha,
                        navigationIcon = {
                            BackNavigationIcon(
                                onClick = { navigator.pop() },
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            AboutContent(
                padding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding(),
                ),
                topAppBarScrollBehavior = topAppBarScrollBehavior,
                lazyListState = lazyListState,
            )
        }
    }
}

@Composable
private fun AboutContent(
    padding: PaddingValues,
    topAppBarScrollBehavior: ScrollBehavior,
    lazyListState: LazyListState,
) {
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val uriHandler = LocalUriHandler.current

    val scrollPadding = pageContentPadding(
        padding,
        padding,
        extraStart = if (isWideScreen) 0.dp else WindowInsets.displayCutout.asPaddingValues().calculateLeftPadding(LayoutDirection.Ltr),
        extraEnd = if (isWideScreen) 0.dp else WindowInsets.displayCutout.asPaddingValues().calculateRightPadding(LayoutDirection.Ltr),
    )
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            overscrollEffect = null,
            modifier = Modifier.fillMaxSize().pageScrollModifiers(
                true,
                true,
                topAppBarScrollBehavior,
            ),
            contentPadding = PaddingValues(
                top = scrollPadding.calculateTopPadding(),
                start = scrollPadding.calculateLeftPadding(LayoutDirection.Ltr),
                end = scrollPadding.calculateRightPadding(LayoutDirection.Ltr),
            ),
        ) {
            item(key = "about") {
                Box {
                    Column(
                        modifier = Modifier.padding(bottom = scrollPadding.calculateBottomPadding()),
                    ) {
                        SmallTitle(stringResource(R.string.about_app_info))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            colors = CardDefaults.defaultColors(
                                MiuixTheme.colorScheme.surfaceContainer,
                                Color.Transparent,
                            ),
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.about_source),
                                endActions = {
                                    Text(
                                        text = "GitHub",
                                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                },
                                onClick = { uriHandler.openUri(REPO_URL) },
                            )
                        }
                        Card(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .padding(top = 12.dp),
                            colors = CardDefaults.defaultColors(
                                MiuixTheme.colorScheme.surfaceContainer,
                                Color.Transparent,
                            ),
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.about_license),
                                endActions = {
                                    Text(
                                        text = "Apache-2.0",
                                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                },
                                onClick = {},
                            )
                            ArrowPreference(
                                title = stringResource(R.string.about_third_party),
                                onClick = { navigator.push(Route.ThirdPartyLicenses) },
                            )
                        }
                        SmallTitle(
                            stringResource(R.string.about_community),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Card(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            colors = CardDefaults.defaultColors(
                                MiuixTheme.colorScheme.surfaceContainer,
                                Color.Transparent,
                            ),
                        ) {
                            ArrowPreference(
                                title = "QQ",
                                endActions = {
                                    Text(
                                        text = stringResource(R.string.about_join),
                                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                },
                                onClick = {},
                            )
                            ArrowPreference(
                                title = "Telegram",
                                endActions = {
                                    Text(
                                        text = stringResource(R.string.about_join),
                                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                },
                                onClick = {},
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
        VerticalScrollBar(
            adapter = rememberScrollBarAdapter(lazyListState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            trackPadding = scrollPadding,
        )
    }
}
