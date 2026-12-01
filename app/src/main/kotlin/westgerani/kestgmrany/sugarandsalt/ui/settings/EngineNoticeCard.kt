package westgerani.kestgmrany.sugarandsalt.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import top.yukonga.miuix.kmp.basic.Text
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.ui.isInDarkTheme

@Composable
internal fun EngineNoticeCard(
    lines: List<String>,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val background = if (isDark) Color(0x332970FF) else Color(0x14175DD6)
    val accent = if (isDark) Color(0xFF7FB6FF) else Color(0xFF1650C8)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.engine_notice_title),
            color = accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        lines.forEach { line ->
            Text(
                modifier = Modifier.padding(top = 6.dp),
                text = "· $line",
                color = accent,
                fontSize = 12.sp,
            )
        }
    }
}
