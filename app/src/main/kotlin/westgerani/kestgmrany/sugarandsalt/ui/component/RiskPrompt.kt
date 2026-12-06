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

package westgerani.kestgmrany.sugarandsalt.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.HighRiskCall
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.R

@Stable
class RiskPromptState {

    var titleRes by mutableStateOf(0)
    var summaryRes by mutableStateOf(0)
    var informational by mutableStateOf(false)
    var show by mutableStateOf(false)
    private var action: (() -> Unit)? = null

    fun request(titleRes: Int, summaryRes: Int, informational: Boolean = false, action: () -> Unit) {
        this.titleRes = titleRes
        this.summaryRes = summaryRes
        this.informational = informational
        this.action = action
        show = true
    }

    fun confirm() {
        action?.invoke()
        show = false
    }

    fun dismiss() {
        show = false
    }
}

@Composable
fun rememberRiskPrompt(): RiskPromptState = remember { RiskPromptState() }

@Composable
fun RiskPromptDialog(
    state: RiskPromptState,
    backdrop: Backdrop?,
) {
    if (state.titleRes == 0) return
    GlassDialog(
        show = state.show,
        onDismissRequest = { state.dismiss() },
        backdrop = backdrop,
        maxWidth = 340.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                modifier = Modifier.size(40.dp),
                imageVector = if (state.informational) {
                    MiuixIcons.Symbol.Info.toImageVector()
                } else {
                    MiuixIcons.Symbol.HighRiskCall.toImageVector()
                },
                contentDescription = null,
                tint = if (state.informational) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.error
                },
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(state.titleRes),
                style = MiuixTheme.textStyles.title4,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(state.summaryRes),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!state.informational) {
                    GlassDialogButton(
                        onClick = { state.dismiss() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.common_cancel),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
                GlassDialogButton(
                    onClick = { state.confirm() },
                    modifier = Modifier.weight(1f),
                    role = if (state.informational) {
                        GlassDialogButtonRole.Primary
                    } else {
                        GlassDialogButtonRole.Destructive
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (state.informational) R.string.common_got_it else R.string.common_confirm,
                        ),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}
