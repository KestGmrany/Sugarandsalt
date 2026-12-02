package westgerani.kestgmrany.sugarandsalt.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.utils.GlassTipIconButton

@Composable
fun HelpActionIcon(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = false,
) {
    GlassTipIconButton(
        onClick = { if (enabled) onClick() },
        tooltip = stringResource(R.string.common_help),
        modifier = modifier,
    ) {
        Icon(
            modifier = Modifier.size(28.dp),
            imageVector = MiuixIcons.Symbol.Help.toImageVector(),
            contentDescription = stringResource(R.string.common_help),
            tint = if (enabled) {
                MiuixTheme.colorScheme.onSurface
            } else {
                MiuixTheme.colorScheme.disabledOnSecondaryVariant
            },
        )
    }
}
