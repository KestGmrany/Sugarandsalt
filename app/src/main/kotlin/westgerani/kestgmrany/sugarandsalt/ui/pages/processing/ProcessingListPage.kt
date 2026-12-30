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

package westgerani.kestgmrany.sugarandsalt.ui.pages.processing

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.nav.transition.NavTransitionCorners
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.ui.navigation.Route
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.HomeImageEntry
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.LocalHomeImageState
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.persistUriPermission
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.GlassTipIconButton
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayer
import westgerani.kestgmrany.sugarandsalt.ui.utils.resolveImageTitle

@Composable
fun ProcessingListPage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val imageState = LocalHomeImageState.current
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }
    val backdrop = rememberBlurBackdrop()

    // More menu lives on the processing list page now: models and settings entries.
    var showMoreMenu by remember { mutableStateOf(false) }
    val moreMenuAnchor = rememberGlassPopupAnchor()
    var pendingRoute by remember { mutableStateOf<Route?>(null) }
    val modelsLabel = stringResource(R.string.models_title)
    val settingsLabel = stringResource(R.string.settings_title)
    val moreEntries = remember(modelsLabel, settingsLabel) {
        listOf(
            DropdownEntry(
                items = listOf(
                    DropdownItem(
                        text = modelsLabel,
                        selected = false,
                        onClick = {
                            showMoreMenu = false
                            pendingRoute = Route.Models
                        },
                    ),
                    DropdownItem(
                        text = settingsLabel,
                        selected = false,
                        onClick = {
                            showMoreMenu = false
                            pendingRoute = Route.Settings
                        },
                    ),
                ),
            ),
        )
    }
    LaunchedEffect(pendingRoute, showMoreMenu) {
        val route = pendingRoute ?: return@LaunchedEffect
        if (!showMoreMenu) {
            delay(220)
            navigator.push(route)
            pendingRoute = null
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                if (imageState.images.none { it.uri == uri }) {
                    imageState.images.add(HomeImageEntry(uri))
                    persistUriPermission(context, uri)
                }
            }
            imageState.revealed = false
            imageState.processed = false
            imageState.decodedUri = null
            imageState.uri = uris.first()
        }
    }

    // Decode every entry that has no bitmap yet.
    LaunchedEffect(imageState.images.size) {
        imageState.images.forEach { entry ->
            if (entry.bitmap == null) {
                val title = resolveImageTitle(context, entry.uri)
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(entry.uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                entry.title = title
                entry.mimeType = withContext(Dispatchers.IO) { context.contentResolver.getType(entry.uri) }
                entry.bitmap = decoded
            }
        }
    }

    // Decode the picked image here too, since the home page is not composed yet.
    LaunchedEffect(imageState.uri) {
        val uri = imageState.uri
        if (uri == null) {
            imageState.bitmap = null
            imageState.decodedUri = null
            imageState.mimeType = null
            return@LaunchedEffect
        }
        if (imageState.decodedUri == uri) return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }
        imageState.mimeType = withContext(Dispatchers.IO) { context.contentResolver.getType(uri) }
        imageState.decodedUri = uri
        imageState.bitmap = decoded
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, backdrop != null) {
                AdaptiveTopAppBar(
                    title = stringResource(R.string.home_image_list),
                    showTopAppBar = true,
                    isWideScreen = LocalIsWideScreen.current,
                    expandable = false,
                    scrollBehavior = topAppBarScrollBehavior,
                    isContentScrolled = contentUnderTopBar,
                    color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                    navigationIcon = {
                        // Close the list and go back to the home page.
                        GlassTipIconButton(
                            onClick = { navigator.push(Route.Main) },
                            tooltip = stringResource(R.string.common_close),
                            size = GlassTopAppBarDefaults.ButtonSize,
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Close1.toImageVector(),
                                contentDescription = stringResource(R.string.common_close),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                    actions = {
                        GlassTipIconButton(
                            onClick = { showMoreMenu = !showMoreMenu },
                            tooltip = stringResource(R.string.common_more),
                            size = GlassTopAppBarDefaults.ButtonSize,
                            modifier = Modifier.glassPopupAnchor(
                                anchor = moreMenuAnchor,
                                cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                floating = true,
                            ),
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.More.toImageVector(),
                                contentDescription = "More",
                                modifier = Modifier
                                    .size(28.dp)
                                    .glassPopupAnchorContent(moreMenuAnchor),
                            )
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        val contentPadding = pageContentPadding(
            innerPadding = innerPadding,
            outerPadding = padding,
        )
        Box(
            modifier = if (backdrop != null) {
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
            } else {
                Modifier.fillMaxSize()
            },
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    // The whole list is the expansion source for the home page.
                    .navTransitionSource(
                        route = Route.Main,
                        containerColor = MiuixTheme.colorScheme.surface,
                        sourceKey = "processing-list",
                    )
                    .pageScrollModifiers(
                        enableScrollEndHaptic = true,
                        showTopAppBar = true,
                        topAppBarScrollBehavior = topAppBarScrollBehavior,
                    ),
                contentPadding = contentPadding,
            ) {
                imageState.images.forEachIndexed { index, entry ->
                    val bitmap = entry.bitmap
                    if (bitmap != null) {
                        item(key = "image_item_$index") {
                            ImageListItem(
                                index = index,
                                bitmap = bitmap,
                                title = entry.title ?: stringResource(R.string.home_no_image),
                            )
                        }
                    }
                }
                item(key = "add_image") {
                    AddImageItem(onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    })
                }
            }
            TopLayer {
                GlassIconDropdownMenu(
                    show = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    anchor = moreMenuAnchor,
                    anchorContent = {
                        Icon(
                            imageVector = MiuixIcons.Symbol.More.toImageVector(),
                            contentDescription = "More",
                            modifier = Modifier.size(28.dp),
                        )
                    },
                    entries = moreEntries,
                    backdrop = backdrop,
                    collapseOnSelection = true,
                )
            }
        }
    }
}

@Composable
private fun ImageListItem(
    index: Int,
    bitmap: android.graphics.Bitmap,
    title: String,
) {
    val navigator = LocalNavigator.current
    val imageState = LocalHomeImageState.current
    val destination = Route.Main
    val containerColor = MiuixTheme.colorScheme.surfaceContainer
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp)
            .navTransitionSource(
                route = destination,
                containerColor = containerColor,
                corners = NavTransitionCorners(CardDefaults.CornerRadius),
                sourceKey = "image-item-$index",
            ),
        onClick = {
            val entry = imageState.images.getOrNull(index)
            if (entry != null && imageState.uri != entry.uri) {
                // Reuse the already decoded bitmap so the home page does not reload it.
                imageState.processed = false
                imageState.uri = entry.uri
                imageState.bitmap = entry.bitmap
                imageState.mimeType = entry.mimeType
                imageState.decodedUri = entry.uri
                imageState.revealed = entry.bitmap != null
            }
            navigator.push(destination)
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(CardDefaults.CornerRadius)),
            )
            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AddImageItem(
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.home_add_image),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
        }
    }
}
