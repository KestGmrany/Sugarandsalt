package westgerani.kestgmrany.sugarandsalt.ui.background

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalAppState
import westgerani.kestgmrany.sugarandsalt.LocalIsWideScreen
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialDepth
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialLayers
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialStore
import westgerani.kestgmrany.sugarandsalt.ui.component.BackNavigationIcon
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveTopAppBar
import westgerani.kestgmrany.sugarandsalt.utils.BlurredBar
import westgerani.kestgmrany.sugarandsalt.utils.pageContentPadding
import westgerani.kestgmrany.sugarandsalt.utils.pageScrollModifiers
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop

private val MODEL_LABELS = listOf("Depth Anything V2 (ViT-S int8)")
private val SHORT_SIDE_LABELS = SpatialDepth.SHORT_SIDES.map { it.toString() }
private val PAN_LABELS = listOf("小", "标准", "大")
private val PAN_VALUES = floatArrayOf(0.7f, 1f, 1.35f)

@Composable
fun BackgroundPage(
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val appState = LocalAppState.current
    val navigator = LocalNavigator.current
    val isWideScreen = LocalIsWideScreen.current
    val backdrop = rememberBlurBackdrop()
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val scrollBehavior = MiuixScrollBehavior()
    val scope = rememberCoroutineScope()

    val initial = remember { SpatialStore.items(context) to SpatialStore.active(context) }
    var items by remember { mutableStateOf(initial.first) }
    var activeKey by remember { mutableStateOf(initial.second) }
    var spatialOn by remember { mutableStateOf(SpatialStore.spatialEnabled(context)) }
    var focused by remember {
        val index = initial.first.indexOfFirst { it.key == initial.second }
        mutableIntStateOf(if (index >= 0) index + 1 else if (initial.first.isEmpty()) 0 else 1)
    }
    var focusPage by remember { mutableIntStateOf(-1) }
    var focusToken by remember { mutableIntStateOf(0) }
    var pendingFocusKey by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var shiftDir by remember { mutableFloatStateOf(0f) }
    var shiftFromPage by remember { mutableIntStateOf(-1) }
    var shiftToken by remember { mutableIntStateOf(0) }

    var modelIndex by remember { mutableIntStateOf(0) }
    var shortSide by remember {
        val index = SpatialDepth.SHORT_SIDES.indexOf(1024)
        mutableIntStateOf(if (index >= 0) index else SpatialDepth.SHORT_SIDES.lastIndex)
    }
    var panIndex by remember {
        val stored = SpatialStore.panScale(context)
        val initial = when {
            stored < 0.85f -> 0
            stored > 1.15f -> 2
            else -> 1
        }
        mutableIntStateOf(initial)
    }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val key = withContext(Dispatchers.IO) { SpatialStore.add(context, uri) }
                SpatialStore.touch()
                pendingFocusKey = key
                reload++
            }
        }
    }

    LaunchedEffect(reload, SpatialStore.revision) {
        val token = SpatialStore.revision
        val loaded = withContext(Dispatchers.IO) {
            SpatialStore.items(context) to SpatialStore.active(context)
        }
        val spatialLoaded = withContext(Dispatchers.IO) { SpatialStore.spatialEnabled(context) }
        if (token != SpatialStore.revision) return@LaunchedEffect
        items = loaded.first
        activeKey = loaded.second
        spatialOn = spatialLoaded
        if (focused > items.size) focused = if (items.isEmpty()) 0 else items.size
        pendingFocusKey?.let { key ->
            val index = items.indexOfFirst { it.key == key }
            if (index >= 0) {
                focusPage = index + 1
                focusToken++
                pendingFocusKey = null
            }
        }
    }

    fun removeDeleted() {
        val key = deletingId ?: return
        val index = items.indexOfFirst { it.key == key }
        if (index < 0) {
            deletingId = null
            return
        }
        val page = index + 1
        shiftDir = if (page < items.size) 1f else -1f
        shiftFromPage = page
        shiftToken++
        val rest = items.filterNot { it.key == key }
        items = rest
        focused = focused.coerceIn(0, rest.size)
        deletingId = null
        Toast.makeText(context, "已移除", Toast.LENGTH_SHORT).show()
        scope.launch {
            withContext(Dispatchers.IO) { SpatialStore.delete(context, key) }
            SpatialStore.touch()
            reload++
        }
    }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive, scrollBehavior) {
                AdaptiveTopAppBar(
                    title = "背景设置",
                    showTopAppBar = true,
                    isWideScreen = isWideScreen,
                    scrollBehavior = scrollBehavior,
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
        val contentPadding = pageContentPadding(innerPadding, padding, isWideScreen)

        val screen = rememberScreenSizePx()
        val density = LocalDensity.current
        val cardWidthDp: Dp = with(density) { (screen.width * CARD_WIDTH_RATIO).toDp() }
        val buttonWidth: Dp = cardWidthDp * 5f / 6f
        val pagerPadding = pagerVPadding(cardWidthDp)
        val selected = items.getOrNull(focused - 1)
        val applied = selected != null && selected.key == activeKey
        val cachedDepth = remember(selected?.key, reload, SpatialStore.revision) {
            selected?.let { SpatialStore.hasDepth(context, it.key) } == true
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pageScrollModifiers(
                        true,
                        true,
                        scrollBehavior,
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .padding(bottom = 32.dp),
            ) {
                Spacer(Modifier.height(BLOCK_GAP))

                CoverCarousel(
                    items = items.map { CoverItem(it.key, it.cover) },
                    initialPage = items.indexOfFirst { it.key == activeKey }
                        .let { if (it >= 0) it + 1 else if (items.isEmpty()) 0 else 1 },
                    activeId = "",
                    deletingId = deletingId,
                    shiftDir = shiftDir,
                    shiftFromPage = shiftFromPage,
                    shiftToken = shiftToken,
                    screen = screen,
                    focusPage = focusPage,
                    focusToken = focusToken,
                    onFocus = { focused = it },
                    onNew = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onClick = {},
                    onDelete = { item ->
                        if (deletingId == null) deletingId = item.id
                    },
                    onDeleteSettled = { removeDeleted() },
                    allowDelete = true,
                )

                Spacer(Modifier.height(BLOCK_GAP - pagerPadding))

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                val item = selected ?: return@Button
                                if (busy) return@Button
                                if (cachedDepth) {
                                    SpatialStore.deleteDepth(context, item.key)
                                    reload++
                                    Toast.makeText(context, "已删除深度缓存", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                busy = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching {
                                            try {
                                                val depth = SpatialStore.generateDepth(
                                                    context,
                                                    item.key,
                                                    SpatialDepth.SHORT_SIDES[
                                                        shortSide.coerceIn(
                                                            0,
                                                            SpatialDepth.SHORT_SIDES.lastIndex,
                                                        ),
                                                    ],
                                                )
                                                runCatching {
                                                    SpatialStore.generateLayers(
                                                        context,
                                                        item.key,
                                                        force = !depth.hitCache,
                                                    )
                                                }.recoverCatching { e ->
                                                    if (e !is OutOfMemoryError) throw e
                                                    SpatialLayers.dropPool()
                                                    System.gc()
                                                    SpatialStore.generateLayers(
                                                        context,
                                                        item.key,
                                                        force = !depth.hitCache,
                                                    )
                                                }.getOrThrow()
                                            } finally {
                                                SpatialDepth.dropPool()
                                                SpatialLayers.dropPool()
                                            }
                                        }
                                    }
                                    busy = false
                                    result.fold(
                                        onSuccess = {
                                            Toast.makeText(context, "已生成", Toast.LENGTH_SHORT).show()
                                            SpatialStore.touch()
                                            reload++
                                        },
                                        onFailure = { e ->
                                            Toast.makeText(
                                                context,
                                                "生成失败：${e.message ?: e.javaClass.simpleName}",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        },
                                    )
                                }
                            },
                            modifier = Modifier.width(buttonWidth),
                            enabled = selected != null && !busy,
                            colors = ButtonDefaults.buttonColors(
                                color = MiuixTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (cachedDepth) {
                                    MiuixTheme.colorScheme.error
                                } else {
                                    MiuixTheme.colorScheme.primary
                                },
                            ),
                        ) {
                            Text(
                                text = when {
                                    busy -> "处理中…"
                                    cachedDepth -> "删除深度缓存"
                                    else -> "生成深度缓存"
                                },
                                style = MiuixTheme.textStyles.button,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        val highlight = selected != null && !applied
                        val buttonBg by animateColorAsState(
                            targetValue = if (highlight) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = tween(BUTTON_FADE_MS),
                        )
                        val buttonFg by animateColorAsState(
                            targetValue = if (highlight) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.primary
                            },
                            animationSpec = tween(BUTTON_FADE_MS),
                        )
                        Button(
                            onClick = {
                                val item = selected ?: return@Button
                                val cancelling = item.key == activeKey
                                scope.launch {
                                    if (cancelling) {
                                        SpatialStore.clearActive(context)
                                    } else {
                                        SpatialStore.setActive(context, item.key)
                                    }
                                    activeKey = if (cancelling) "" else item.key
                                }
                            },
                            modifier = Modifier.width(buttonWidth),
                            enabled = selected != null,
                            colors = ButtonDefaults.buttonColorsPrimary(
                                color = buttonBg,
                                disabledColor = buttonBg.copy(alpha = 0.35f),
                                contentColor = buttonFg,
                                disabledContentColor = buttonFg.copy(alpha = 0.6f),
                            ),
                        ) {
                            Text(
                                text = if (applied) "取消应用" else "应用",
                                style = MiuixTheme.textStyles.button,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(BLOCK_GAP))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    SwitchPreference(
                        title = "空间背景",
                        summary = "关闭后主页只显示静态背景",
                        checked = spatialOn,
                        onCheckedChange = {
                            spatialOn = it
                            SpatialStore.setSpatialEnabled(context, it)
                        },
                    )
                    DropdownRow(
                        backdrop = backdrop,
                        title = "模型选择",
                        options = MODEL_LABELS,
                        selectedIndex = modelIndex,
                        onSelect = { modelIndex = it },
                    )
                    DropdownRow(
                        backdrop = backdrop,
                        title = "缓存推理分辨率",
                        summary = "数值越大，效果越好，速度越慢",
                        options = SHORT_SIDE_LABELS,
                        selectedIndex = shortSide,
                        onSelect = { shortSide = it },
                    )
                    DropdownRow(
                        backdrop = backdrop,
                        title = "效果幅度",
                        summary = "数值越大，转动时画面位移越明显",
                        options = PAN_LABELS,
                        selectedIndex = panIndex,
                        onSelect = {
                            panIndex = it
                            SpatialStore.setPanScale(context, PAN_VALUES[it])
                        },
                    )
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 12.dp),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    BasicComponent(
                        title = "清除所有深度缓存",
                        summary = null,
                        titleColor = BasicComponentColors(
                            color = MiuixTheme.colorScheme.error,
                            disabledColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                        ),
                        onClick = {
                            scope.launch {
                                val count = withContext(Dispatchers.IO) {
                                    SpatialStore.clearAll(context)
                                }
                                SpatialStore.touch()
                                Toast.makeText(
                                    context,
                                    "已清除 $count 项深度缓存",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                reload++
                            }
                        },
                    )
                }
            }
        }
    }
}
