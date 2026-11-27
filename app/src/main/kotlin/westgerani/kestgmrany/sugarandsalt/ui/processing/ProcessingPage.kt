package westgerani.kestgmrany.sugarandsalt.ui.processing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Ram
import top.yukonga.miuix.kmp.icon.glass.SettingsOutline
import westgerani.kestgmrany.sugarandsalt.LocalMainPagerState
import westgerani.kestgmrany.sugarandsalt.UIConstants
import westgerani.kestgmrany.sugarandsalt.utils.LocalAppPageInsets

@Composable
fun ProcessingPage(
    padding: PaddingValues,
) {
    val mainPagerState = LocalMainPagerState.current
    val insets = LocalAppPageInsets.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(insets.contentInsets),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassIconButton(
                onClick = { mainPagerState.animateToPage(UIConstants.MODEL_PAGE_INDEX) },
            ) {
                Icon(
                    imageVector = MiuixIcons.Glass.Ram,
                    contentDescription = "模型",
                )
            }
            GlassIconButton(
                onClick = { mainPagerState.animateToPage(UIConstants.SETTINGS_PAGE_INDEX) },
            ) {
                Icon(
                    imageVector = MiuixIcons.Glass.SettingsOutline,
                    contentDescription = "设置",
                )
            }
        }
    }
}
