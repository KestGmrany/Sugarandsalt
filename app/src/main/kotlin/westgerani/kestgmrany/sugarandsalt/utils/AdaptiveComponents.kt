package westgerani.kestgmrany.sugarandsalt.utils

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import westgerani.kestgmrany.sugarandsalt.LocalAppState

@Composable
fun AdaptiveIconButton(
    onClick: () -> Unit,
    standardIcon: ImageVector,
    glassIcon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalAppState.current.miuixUiVersion == 1) {
        GlassIconButton(
            onClick = { if (enabled) onClick() },
            modifier = if (enabled) modifier else modifier.alpha(0.38f),
        ) {
            Icon(
                imageVector = glassIcon,
                contentDescription = contentDescription,
                modifier = Modifier.size(28.dp),
            )
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            Icon(
                imageVector = standardIcon,
                contentDescription = contentDescription,
            )
        }
    }
}

@Composable
fun AdaptiveDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    backdrop: Backdrop? = null,
) {
    if (LocalAppState.current.miuixUiVersion == 1) {
        GlassDropdownPreference(
            onSelectedIndexChange = onSelectedIndexChange,
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            backdrop = backdrop,
            modifier = modifier,
            enabled = enabled,
            summary = summary,
        )
    } else {
        OverlayDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            modifier = modifier,
            summary = summary,
            enabled = enabled,
            onSelectedIndexChange = onSelectedIndexChange,
        )
    }
}

@Composable
fun AdaptiveBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    insideMargin: DpSize,
    backdrop: Backdrop? = null,
    content: @Composable () -> Unit,
) {
    if (LocalAppState.current.miuixUiVersion == 1) {
        GlassBottomSheet(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = backdrop,
            title = title,
            insideMargin = insideMargin,
        ) {
            content()
        }
    } else {
        OverlayBottomSheet(
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
            insideMargin = insideMargin,
        ) {
            content()
        }
    }
}
