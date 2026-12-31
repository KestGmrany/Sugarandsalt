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

package westgerani.kestgmrany.sugarandsalt.ui.pages.models

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.annotation.StringRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.Close
import top.yukonga.miuix.kmp.icon.symbol.Cutout
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.FolderFill
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.ui.navigation.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.data.ModelImportResult
import westgerani.kestgmrany.sugarandsalt.data.ModelPrepareResult
import westgerani.kestgmrany.sugarandsalt.data.ModelStore
import westgerani.kestgmrany.sugarandsalt.data.ModelFiles
import westgerani.kestgmrany.sugarandsalt.data.ModelVariant
import westgerani.kestgmrany.sugarandsalt.data.UpscalePackage
import westgerani.kestgmrany.sugarandsalt.upscale.WeightPrecision
import westgerani.kestgmrany.sugarandsalt.ui.utils.LocalAppPageInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveDropdownPreference
import westgerani.kestgmrany.sugarandsalt.ui.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.ui.utils.appPageHorizontalInsets
import westgerani.kestgmrany.sugarandsalt.ui.utils.GlassTipIconButton
import westgerani.kestgmrany.sugarandsalt.ui.utils.TopLayer
import westgerani.kestgmrany.sugarandsalt.ui.utils.TooltipIconButton
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.ui.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.ui.utils.rememberBlurBackdrop
import java.util.Locale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import westgerani.kestgmrany.sugarandsalt.R

@Composable
fun ModelPage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val searchBackdrop = rememberBlurBackdrop()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val blurActive = backdrop != null
    val searchContentTop = LocalAppPageInsets.current.safeInsets.asPaddingValues().calculateTopPadding() +
        GlassSearchOverlayDefaults.BarHeight + 20.dp
    val pageInsets = LocalAppPageInsets.current
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val addSheetScrollState = rememberScrollState()
    val detailSheetScrollState = rememberScrollState()
    val contentUnderTopBar by remember(lazyListState) {
        computedStateOf { lazyListState.canScrollBackward }
    }
    val scope = rememberCoroutineScope()

    var packages by remember { mutableStateOf<List<UpscalePackage>>(emptyList()) }
    var modelsLoaded by remember { mutableStateOf(false) }
    var enabledId by remember { mutableStateOf<String?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var detailPackage by remember { mutableStateOf<UpscalePackage?>(null) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    val searchBarAlpha = rememberGlassSearchBarAlpha(showSearch)
    var pendingDetail by remember { mutableStateOf<UpscalePackage?>(null) }
    val filterAnchor = rememberGlassPopupAnchor()
    var sortMode by remember { mutableStateOf(0) }
    var taskFilter by remember { mutableStateOf(0) }

    val hasModels = packages.isNotEmpty()
    val canSearch = packages.size >= MinModelsForSearch
    val hasTabModels = packages.isNotEmpty()
    val sortOptions = listOf(
        stringResource(R.string.models_sort_name),
        stringResource(R.string.models_sort_size),
        stringResource(R.string.models_sort_added),
    )
    val taskFilterOptions = listOf(
        stringResource(R.string.models_task_all),
        stringResource(R.string.models_task_upscale),
        stringResource(R.string.models_task_matting),
    )
    val filterEntries = listOf(
        DropdownEntry(
            items = sortOptions.mapIndexed { index, label ->
                DropdownItem(
                    text = label,
                    selected = sortMode == index,
                    onClick = { sortMode = index },
                )
            },
        ),
        DropdownEntry(
            items = listOf(
                DropdownItem(
                    text = stringResource(R.string.model_task),
                    children = taskFilterOptions.mapIndexed { index, label ->
                        DropdownItem(
                            text = label,
                            selected = taskFilter == index,
                            onClick = { taskFilter = index },
                        )
                    },
                ),
            ),
        ),
    )
    val filteredPackages = packages
        .filter { modelPackage ->
            val isMatting = modelPackage.manifest.task.equals("matting", ignoreCase = true)
            when (taskFilter) {
                1 -> !isMatting
                2 -> isMatting
                else -> true
            }
        }
        .let { list ->
            when (sortMode) {
                1 -> list.sortedBy { it.sizeBytes }
                2 -> list.sortedByDescending { it.dir.lastModified() }
                else -> list.sortedBy { it.name.lowercase() }
            }
        }
    var preparing by remember { mutableStateOf(false) }
    var prepared by remember { mutableStateOf<ModelPrepareResult.Ready?>(null) }
    var prepareError by remember { mutableStateOf<String?>(null) }
    var prepareToken by remember { mutableStateOf(0) }

    suspend fun reload() {
        packages = withContext(Dispatchers.IO) { ModelStore.listPackages(context) }
        enabledId = withContext(Dispatchers.IO) { ModelStore.selectedId(context) }
        modelsLoaded = true
    }

    // Only one model is enabled at a time, so enabling a package simply selects its first
    // variant and everything else drops back to the dimmed state.
    fun enable(modelPackage: UpscalePackage) {
        val target = modelPackage.models.firstOrNull() ?: return
        enabledId = target.id
        scope.launch {
            withContext(Dispatchers.IO) { ModelStore.setSelectedId(context, target.id) }
        }
    }

    val dismissAddSheet: () -> Unit = {
        prepareToken++
        prepared?.let { ModelStore.discardModel(it) }
        prepared = null
        prepareError = null
        preparing = false
        showAddSheet = false
    }

    val confirmImport: () -> Unit = {
        val ready = prepared
        if (ready != null) {
            prepared = null
            prepareError = null
            showAddSheet = false
            scope.launch {
                val result = withContext(Dispatchers.IO) { ModelStore.commitModel(context, ready) }
                Toast.makeText(
                    context,
                    when (result) {
                        is ModelImportResult.Success -> context.getString(R.string.models_imported, result.manifest.name)
                        is ModelImportResult.Failure -> result.message
                    },
                    Toast.LENGTH_SHORT,
                ).show()
                reload()
            }
        }
    }

    val packagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            prepareToken++
            val token = prepareToken
            preparing = true
            prepared = null
            prepareError = null
            showAddSheet = true
            scope.launch {
                val result = withContext(Dispatchers.IO) { ModelStore.prepareModel(context, uri) }
                if (token == prepareToken) {
                    when (result) {
                        is ModelPrepareResult.Ready -> prepared = result
                        is ModelPrepareResult.Failure -> prepareError = result.message
                    }
                    preparing = false
                } else {
                    if (result is ModelPrepareResult.Ready) ModelStore.discardModel(result)
                }
            }
        }
    }

    fun delete(modelPackage: UpscalePackage) {
        scope.launch {
            val deleted = withContext(Dispatchers.IO) { ModelStore.deleteModel(context, modelPackage) }
            Toast.makeText(
                context,
                if (deleted) {
                    context.getString(R.string.models_deleted, modelPackage.name)
                } else {
                    context.getString(R.string.models_delete_failed, modelPackage.name)
                },
                Toast.LENGTH_SHORT,
            ).show()
            reload()
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { ModelStore.cleanStaleImports(context) }
        reload()
    }

    LaunchedEffect(imeVisible, pendingDetail) {
        val pending = pendingDetail
        if (!imeVisible && pending != null) {
            detailPackage = pending
            showDetailSheet = true
            pendingDetail = null
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background),
        contentWindowInsets = WindowInsets(0),
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = searchBarAlpha.value }
                .then(if (showSearch) Modifier.clearAndSetSemantics { } else Modifier),
            topBar = {
                BlurredBar(backdrop, blurActive) {
                    AdaptiveTopAppBar(
                        title = stringResource(R.string.models_title),
                        showTopAppBar = true,
                        isWideScreen = isWideScreen,
                        scrollBehavior = topAppBarScrollBehavior,
                        isContentScrolled = contentUnderTopBar,
                        color = barColor,
                        navigationIcon = {
                            BackNavigationIcon(onClick = { navigator.pop() })
                        },
                        actions = {
                            GlassTipIconButton(
                                onClick = { if (canSearch) showSearch = true },
                                tooltip = stringResource(R.string.models_search),
                                size = GlassTopAppBarDefaults.ButtonSize,
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                                    contentDescription = stringResource(R.string.models_search),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .alpha(if (modelsLoaded && !canSearch) 0.38f else 1f),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            GlassTipIconButton(
                                onClick = { if (hasModels) showFilterMenu = !showFilterMenu },
                                tooltip = stringResource(R.string.models_filter),
                                size = GlassTopAppBarDefaults.ButtonSize,
                                modifier = Modifier
                                    .glassPopupAnchor(
                                        anchor = filterAnchor,
                                        cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                        floating = true,
                                    ),
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Filter.toImageVector(),
                                    contentDescription = stringResource(R.string.models_filter),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .alpha(if (modelsLoaded && !hasModels) 0.38f else 1f)
                                        .glassPopupAnchorContent(filterAnchor),
                                )
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            val bottomInset = with(LocalDensity.current) {
                LocalAppPageInsets.current.contentInsets.getBottom(this).toDp()
            }
            val contentPadding = pageContentPadding(
                innerPadding = innerPadding,
                outerPadding = padding,
                extraBottom = bottomInset + 24.dp + AddButtonSize,
            )
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                ) {
                    if (!modelsLoaded) {
                        Box(modifier = Modifier.fillMaxSize())
                    } else if (!hasTabModels) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.FolderFill.toImageVector(),
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(96.dp),
                            )
                            Text(
                                text = stringResource(R.string.home_no_models),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    } else {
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
                            if (filteredPackages.isEmpty()) {
                                item(key = "modelsTabEmpty") {
                                    Card(
                                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.models_tab_empty),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            }
                            filteredPackages.forEach { modelPackage ->
                                item(key = modelPackage.id) {
                                    Box(modifier = Modifier.animateItem()) {
                                        ModelCard(
                                            model = modelPackage.toCardData(),
                                            selected = enabledId?.startsWith("${modelPackage.id}/") == true,
                                            onDetails = {
                                                detailPackage = modelPackage
                                                showDetailSheet = true
                                            },
                                            onDelete = { delete(modelPackage) },
                                            onEnabledChange = { enable(modelPackage) },
                                        )
                                    }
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
                GlassFloatingActionButton(
                    onClick = { packagePicker.launch(arrayOf("*/*")) },
                    backdrop = backdrop,
                    size = AddButtonSize,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 24.dp)
                        .padding(bottom = bottomInset + 24.dp),
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                        contentDescription = stringResource(R.string.models_add),
                        tint = MiuixTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                TopLayer {
                    GlassIconDropdownMenu(
                        show = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false },
                        anchor = filterAnchor,
                        anchorContent = {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Filter.toImageVector(),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                            )
                        },
                        entries = filterEntries,
                        backdrop = backdrop,
                        collapseOnSelection = false,
                )
            }
            }
            GlassBottomSheet(
                show = showAddSheet,
                onDismissRequest = dismissAddSheet,
                backdrop = backdrop,
                insideMargin = DpSize(0.dp, 0.dp),
                progressiveBlur = true,
                scrollOffset = { addSheetScrollState.value.toFloat() },
                material = GlassBottomSheetDefaults.material(),
                stroke = GlassBottomSheetDefaults.stroke(),
                title = stringResource(R.string.models_add),
                startAction = {
                    GlassIconButton(
                        onClick = dismissAddSheet,
                        modifier = Modifier.padding(start = 12.dp),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Close.toImageVector(),
                            contentDescription = stringResource(R.string.common_cancel),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
                endAction = {
                    GlassIconButton(
                        onClick = confirmImport,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Ok.toImageVector(),
                            contentDescription = stringResource(R.string.common_confirm),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
            ) { sheetPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(addSheetScrollState)
                        .padding(sheetPadding)
                        .padding(horizontal = 12.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                ) {
                    val ready = prepared
                    val error = prepareError
                    when {
                        preparing -> SheetNotice(stringResource(R.string.models_prepare_running), backdrop = backdrop)
                        error != null -> SheetNotice(error, backdrop = backdrop)
                        ready != null -> PackageSummary(ready = ready, backdrop = backdrop)
                    }
                }
            }
        }
        GlassSearchOverlay(
            expanded = showSearch,
            onDismissRequest = { showSearch = false },
            label = stringResource(R.string.models_search),
            modifier = if (searchBackdrop != null) Modifier.layerBackdrop(searchBackdrop) else Modifier,
            scrollMaterialThreshold = 0.dp,
            topInsets = pageInsets.safeInsets.only(WindowInsetsSides.Top),
            searchTopPadding = { pageInsets.searchTop() },
            horizontalInsetsModifier = Modifier.appPageHorizontalInsets(),
            scrollOffset = {
                if (searchListState.firstVisibleItemIndex > 0) {
                    Float.MAX_VALUE
                } else {
                    searchListState.firstVisibleItemScrollOffset.toFloat()
                }
            },
            blurEnabled = blurActive,
            searchIcon = MiuixIcons.Symbol.Search.toImageVector(),
            closeIcon = MiuixIcons.Symbol.Close.toImageVector(),
        ) { query ->
            val keyword = query.trim()
            val searchResults = remember(keyword, packages) {
                if (keyword.isEmpty()) {
                    emptyList()
                } else {
                    val lower = keyword.lowercase()
                    packages
                        .filter { modelPackage ->
                            modelPackage.name.lowercase().contains(lower) ||
                                modelPackage.id.lowercase().contains(lower) ||
                                modelPackage.tags.any { tag -> tag.lowercase().contains(lower) }
                        }
                }
            }
            LazyColumn(
                state = searchListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = searchContentTop),
            ) {
                if (keyword.isNotEmpty() && searchResults.isEmpty()) {
                    item(key = "searchEmpty") {
                        Text(
                            text = stringResource(R.string.models_search_empty),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                searchResults.forEach { modelPackage ->
                    item(key = modelPackage.id) {
                        ModelCard(
                            model = modelPackage.toCardData(),
                            selected = enabledId?.startsWith("${modelPackage.id}/") == true,
                            onDetails = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                pendingDetail = modelPackage
                            },
                            onDelete = { delete(modelPackage) },
                            onEnabledChange = { enable(modelPackage) },
                        )
                    }
                }
            }
        }
        GlassBottomSheet(
            show = showDetailSheet,
            onDismissRequest = { showDetailSheet = false },
            backdrop = if (showSearch) searchBackdrop else backdrop,
            insideMargin = DpSize(0.dp, 0.dp),
            progressiveBlur = true,
            scrollOffset = { detailSheetScrollState.value.toFloat() },
            material = GlassBottomSheetDefaults.material(),
            stroke = GlassBottomSheetDefaults.stroke(),
            title = detailPackage?.name.orEmpty(),
        ) { sheetPadding ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(detailSheetScrollState)
                    .padding(sheetPadding)
                    .padding(horizontal = 12.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
                val detail = detailPackage
                if (detail != null) {
                    DetailContent(pkg = detail, backdrop = if (showSearch) searchBackdrop else backdrop)
                }
            }
        }
    }
}

private val AddButtonSize = 56.dp

@Composable
private fun SheetCard(
    backdrop: Backdrop?,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        colors = if (backdrop == null) {
            GlassCardDefaults.colors(color = MiuixTheme.colorScheme.secondaryContainer)
        } else {
            GlassCardDefaults.colors()
        },
        content = content,
    )
}

@Composable
private fun SheetNotice(text: String, backdrop: Backdrop?) {
    SheetCard(backdrop = backdrop) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun PackagePreview(ready: ModelPrepareResult.Ready, backdrop: Backdrop?) {
    SheetCard(backdrop = backdrop) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.compressed_file),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ready.archiveName.ifEmpty { ready.modelNames.firstOrNull().orEmpty() },
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = ready.archiveSize.toReadableSize(),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun PackageSummary(
    ready: ModelPrepareResult.Ready,
    backdrop: Backdrop?,
) {
    val manifest = ready.manifest
    var variantIndex by remember(ready.root) { mutableStateOf(0) }
    var afterImportIndex by remember(ready.root) { mutableStateOf(0) }
    val afterImportItems = listOf(
        stringResource(R.string.models_sheet_after_select),
        stringResource(R.string.models_sheet_after_add),
    )
    val variantCount = manifest.models.size.coerceAtLeast(1)
    val scales = manifest.models
        .mapNotNull { it.scale }
        .ifEmpty { listOf(manifest.scale) }
        .distinct()
        .sorted()
        .joinToString(" · ") { "${it}×" }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PackagePreview(ready = ready, backdrop = backdrop)
        SheetCard(backdrop = backdrop) {
            if (ready.modelNames.isNotEmpty()) {
                AdaptiveDropdownPreference(
                    backdrop = backdrop,
                    title = stringResource(R.string.models_sheet_variant),
                    items = ready.modelNames,
                    selectedIndex = variantIndex.coerceIn(0, ready.modelNames.lastIndex),
                    onSelectedIndexChange = { variantIndex = it },
                )
            }
            AdaptiveDropdownPreference(
                backdrop = backdrop,
                title = stringResource(R.string.models_sheet_after_import),
                items = afterImportItems,
                selectedIndex = afterImportIndex.coerceIn(0, afterImportItems.lastIndex),
                onSelectedIndexChange = { afterImportIndex = it },
            )
        }
        SheetCard(backdrop = backdrop) {
            BasicComponent(
                title = stringResource(R.string.model_task),
                summary = stringResource(
                    if (manifest.task.equals("matting", ignoreCase = true)) {
                        R.string.processing_matting
                    } else {
                        R.string.model_task_upscale
                    },
                ),
            )
            if (!manifest.task.equals("matting", ignoreCase = true)) {
                BasicComponent(
                    title = stringResource(R.string.model_scale),
                    summary = scales,
                )
            }
            BasicComponent(
                title = stringResource(R.string.model_format),
                summary = manifest.models.formats(manifest.files),
            )
            BasicComponent(
                title = stringResource(R.string.model_weight_precision),
                summary = ready.weightPrecision?.let { value ->
                    WeightPrecision.label(value) +
                        if (ready.weightPrecisionDetected) {
                            stringResource(R.string.model_weight_precision_detected)
                        } else {
                            ""
                        }
                } ?: stringResource(R.string.model_weight_precision_unknown),
            )
            BasicComponent(
                title = stringResource(R.string.model_variants),
                summary = stringResource(R.string.models_variant_count, variantCount),
            )
            if (manifest.tags.isNotEmpty()) {
                BasicComponent(
                    title = stringResource(R.string.model_tags),
                    summary = manifest.tags.joinToString(" · "),
                )
            }
            BasicComponent(
                title = stringResource(R.string.model_input),
                summary = with(manifest.input) {
                    stringResource(R.string.model_input_summary, layout, dtype, channels, range) +
                        if (dynamic) stringResource(R.string.model_dynamic_suffix) else ""
                },
            )
            if (manifest.tiling.tileSize > 0) {
                BasicComponent(
                    title = stringResource(R.string.model_tiling),
                    summary = stringResource(
                        R.string.model_tiling_summary,
                        manifest.tiling.tileSize,
                        manifest.tiling.overlap,
                    ),
                )
            }
            manifest.author?.let { author ->
                if (author.name.isNotBlank()) {
                    BasicComponent(
                        title = stringResource(R.string.model_author),
                        summary = author.name,
                    )
                }
            }
        }
    }
}

private const val MinModelsForSearch = 5

// Same alpha the toolbar uses for a disabled button.
private const val DisabledAlpha = 0.38f

private data class ModelCardData(
    val name: String,
    val formats: String,
    val precision: String?,
    val task: ModelTask,
    val scales: String,
    val variants: Int,
    val description: String,
)

private enum class ModelTask(@StringRes val labelRes: Int) {
    Upscale(R.string.model_task_upscale),
    Matting(R.string.processing_matting),
}

private fun Collection<ModelVariant>.formats(fallback: ModelFiles?): String = mapNotNull { variant ->
    (variant.files?.model ?: fallback?.model)?.substringAfterLast('.', "")?.takeIf { it.isNotEmpty() }?.lowercase()
}.distinct().sorted().joinToString(" · ") { ".$it" }.ifEmpty { "ONNX" }

private fun UpscalePackage.formats(): String = models.mapNotNull { model ->
    model.modelFile.extension.takeIf { it.isNotEmpty() }?.lowercase()
}.distinct().sorted().joinToString(" · ") { ".$it" }.ifEmpty { "ONNX" }

private fun UpscalePackage.toCardData(): ModelCardData = ModelCardData(
    name = name,
    formats = formats(),
    precision = weightPrecision?.let { WeightPrecision.label(it) },
    task = if (manifest.task.equals("matting", ignoreCase = true)) ModelTask.Matting else ModelTask.Upscale,
    scales = scales.joinToString("/"),
    variants = models.size,
    description = readme
        ?.lineSequence()
        ?.map { it.trim().trimStart('#').trim() }
        ?.firstOrNull { it.isNotEmpty() }
        .orEmpty(),
)

@Composable
private fun ModelCard(
    model: ModelCardData,
    selected: Boolean,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
    onEnabledChange: () -> Unit,
) {
    // An unenabled card is dimmed the same way a disabled toolbar button is.
    val contentAlpha = if (selected) 1f else DisabledAlpha
    Card(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = model.name,
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                model.precision?.let { precision ->
                    ModelTag(text = precision)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Switch(
                    checked = selected,
                    onCheckedChange = { checked -> if (checked) onEnabledChange() },
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = model.description,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha)
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ModelBadge(
                    icon = if (model.task == ModelTask.Matting) MiuixIcons.Symbol.Cutout.toImageVector() else MiuixIcons.Symbol.AiScan.toImageVector(),
                    text = stringResource(model.task.labelRes),
                )
                if (model.task == ModelTask.Upscale) {
                    ModelBadge(icon = MiuixIcons.Symbol.Photos.toImageVector(), text = "x" + model.scales)
                }
                ModelBadge(icon = MiuixIcons.Symbol.Ai.toImageVector(), text = stringResource(R.string.models_variant_count, model.variants))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TooltipIconButton(
                    tooltip = stringResource(R.string.model_detail_title),
                    onClick = onDetails,
                    backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                    cornerRadius = 20.dp,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Info.toImageVector(),
                        contentDescription = stringResource(R.string.model_detail_title),
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
                TooltipIconButton(
                    tooltip = stringResource(R.string.models_delete),
                    onClick = onDelete,
                    backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                    cornerRadius = 20.dp,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Delete.toImageVector(),
                        contentDescription = stringResource(R.string.models_delete),
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelBadge(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ModelTag(text: String) {
    Box(
        modifier = Modifier
            .padding(start = 8.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

internal fun Long.toReadableSize(): String {
    if (this < 1024L) return "$this B"
    val units = listOf("KB", "MB", "GB")
    var value = this.toDouble() / 1024.0
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return String.format(Locale.getDefault(), "%.1f %s", value, units[index])
}

@Composable
private fun DetailContent(pkg: UpscalePackage, backdrop: Backdrop?) {
    val uriHandler = LocalUriHandler.current
    val manifest = pkg.manifest
    val isMatting = manifest.task.equals("matting", ignoreCase = true)
    val repository = manifest.repository
    val license = manifest.license
    val authorGithub = manifest.author?.github?.takeIf { it.isNotBlank() }
    val precision = pkg.weightPrecision?.let { value ->
        WeightPrecision.label(value) +
            if (pkg.weightPrecisionDetected) {
                stringResource(R.string.model_weight_precision_detected)
            } else {
                ""
            }
    } ?: stringResource(R.string.model_weight_precision_unknown)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        pkg.readme?.trim()?.takeIf { it.isNotEmpty() }?.let { readme ->
            SheetCard(backdrop = backdrop) {
                Text(
                    text = readme.replace(Regex("\\n{3,}"), "\\n\\n"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurface,
                )
            }
        }
        SheetCard(backdrop = backdrop) {
            BasicComponent(
                title = stringResource(R.string.model_task),
                summary = stringResource(
                    if (isMatting) R.string.processing_matting else R.string.model_task_upscale,
                ),
            )
            if (!isMatting) {
                BasicComponent(
                    title = stringResource(R.string.model_scale),
                    summary = pkg.scales.joinToString(" · ") { "${it}×" },
                )
            }
            BasicComponent(
                title = stringResource(R.string.model_format),
                summary = pkg.formats(),
            )
            BasicComponent(
                title = stringResource(R.string.model_weight_precision),
                summary = precision,
            )
            BasicComponent(
                title = stringResource(R.string.model_input),
                summary = with(manifest.input) {
                    stringResource(R.string.model_input_summary, layout, dtype, channels, range) +
                        if (dynamic) stringResource(R.string.model_dynamic_suffix) else ""
                },
            )
            if (manifest.tiling.tileSize > 0) {
                BasicComponent(
                    title = stringResource(R.string.model_tiling),
                    summary = stringResource(
                        R.string.model_tiling_summary,
                        manifest.tiling.tileSize,
                        manifest.tiling.overlap,
                    ),
                )
            }
            BasicComponent(
                title = stringResource(R.string.model_size),
                summary = pkg.sizeBytes.toReadableSize(),
            )
            if (manifest.tags.isNotEmpty()) {
                BasicComponent(
                    title = stringResource(R.string.model_tags),
                    summary = manifest.tags.joinToString(" · "),
                )
            }
            manifest.author?.let { author ->
                if (author.name.isNotBlank()) {
                    BasicComponent(
                        title = stringResource(R.string.model_author),
                        summary = author.name,
                    )
                }
            }
        }
        SheetCard(backdrop = backdrop) {
            pkg.models.forEach { model ->
                BasicComponent(
                    title = model.name,
                    summary = buildString {
                        if (!isMatting) {
                            append("x${model.scale}")
                            append(" · ")
                        }
                        append(model.modelFile.name)
                        model.weightsFile?.let { weights ->
                            append(" + ")
                            append(weights.name)
                        }
                    },
                )
            }
        }
        if (repository != null || license != null || authorGithub != null) {
            SheetCard(backdrop = backdrop) {
                repository?.let { uri ->
                    ArrowPreference(
                        title = stringResource(R.string.model_repository),
                        endActions = {
                            Text(
                                text = stringResource(R.string.model_tap_to_open),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                maxLines = 1,
                            )
                        },
                        onClick = { uriHandler.openUri(uri) },
                    )
                }
                license?.let { value ->
                    ArrowPreference(
                        title = stringResource(R.string.model_license),
                        endActions = {
                            Text(
                                text = value,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        onClick = { uriHandler.openUri(licenseUrl(value)) },
                    )
                }
                authorGithub?.let { uri ->
                    ArrowPreference(
                        title = stringResource(R.string.model_author_page),
                        endActions = {
                            Text(
                                text = stringResource(R.string.model_tap_to_open),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                maxLines = 1,
                            )
                        },
                        onClick = { uriHandler.openUri(uri) },
                    )
                }
            }
        }
    }
}


private fun licenseUrl(license: String): String {
    val trimmed = license.trim()
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://spdx.org/licenses/${trimmed.replace(" ", "-")}.html"
    }
}
