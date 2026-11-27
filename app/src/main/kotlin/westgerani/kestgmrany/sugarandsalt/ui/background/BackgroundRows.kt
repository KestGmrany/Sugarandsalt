package westgerani.kestgmrany.sugarandsalt.ui.background

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.blur.Backdrop
import westgerani.kestgmrany.sugarandsalt.utils.AdaptiveDropdownPreference

@Composable
internal fun DropdownRow(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    summary: String? = null,
    enabled: Boolean = true,
    backdrop: Backdrop? = null,
) {
    AdaptiveDropdownPreference(
        title = title,
        items = options,
        selectedIndex = selectedIndex,
        onSelectedIndexChange = onSelect,
        summary = summary,
        enabled = enabled,
        backdrop = backdrop,
    )
}
