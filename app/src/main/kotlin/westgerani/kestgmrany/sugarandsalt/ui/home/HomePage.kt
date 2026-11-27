package westgerani.kestgmrany.sugarandsalt.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.File
import top.yukonga.miuix.kmp.icon.glass.Ram
import top.yukonga.miuix.kmp.icon.glass.SettingsOutline
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.LocalNavigator
import westgerani.kestgmrany.sugarandsalt.navigation.Route
import westgerani.kestgmrany.sugarandsalt.utils.LocalAppPageInsets
import westgerani.kestgmrany.sugarandsalt.utils.rememberBlurBackdrop

@Composable
fun HomePage() {
    val navigator = LocalNavigator.current
    val insets = LocalAppPageInsets.current
    val backdrop = rememberBlurBackdrop()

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
                onClick = { navigator.push(Route.Models) },
            ) {
                Icon(
                    imageVector = MiuixIcons.Glass.Ram,
                    contentDescription = "模型",
                )
            }
            GlassIconButton(
                onClick = { navigator.push(Route.Settings) },
            ) {
                Icon(
                    imageVector = MiuixIcons.Glass.SettingsOutline,
                    contentDescription = "设置",
                )
            }
        }
        GlassFloatingToolbar(
            backdrop = backdrop,
            cornerRadius = 20.dp,
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = MiuixIcons.Glass.Add,
                        contentDescription = "添加",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = MiuixIcons.Glass.File,
                        contentDescription = "文件",
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}
