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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.R

/**
 * Update prompt shown when a newer release is available. The header is centered: the app icon
 * sits above the version label, the package size keeps a secondary line, and the changelog link
 * opens the release notes page from the settings screen.
 */
@Composable
fun UpdateAvailableDialog(
    show: Boolean,
    version: String,
    packageSize: String?,
    backdrop: Backdrop?,
    progress: Int = -1,
    onDismissRequest: () -> Unit,
    onDownload: () -> Unit,
    onViewChangelog: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
) {
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = null,
        maxWidth = 340.dp,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.app_icon),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
            Text(
                text = stringResource(R.string.update_dialog_title, version),
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = stringResource(
                    R.string.update_dialog_size,
                    packageSize ?: stringResource(R.string.update_dialog_unknown_size),
                ),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            val summaryText = stringResource(R.string.update_dialog_summary)
            val changelogText = stringResource(R.string.update_dialog_changelog)
            val linkStart = summaryText.length
            val linkEnd = linkStart + changelogText.length
            val summaryAnnotated = buildAnnotatedString {
                append(summaryText)
                append(changelogText)
                addLink(
                    LinkAnnotation.Clickable(
                        tag = "changelog",
                        styles = TextLinkStyles(
                            style = SpanStyle(color = MiuixTheme.colorScheme.primary),
                        ),
                        linkInteractionListener = { onViewChangelog() },
                    ),
                    linkStart,
                    linkEnd,
                )
            }
            Text(
                text = summaryAnnotated,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 6.dp),
            )
            val downloading = progress in 0..100
            val fraction = if (downloading) progress / 100f else 0f
            val label = if (downloading) "$progress%" else stringResource(R.string.update_dialog_download)
            val labelColor = if (downloading && fraction >= 0.5f) {
                MiuixTheme.colorScheme.onPrimary
            } else {
                MiuixTheme.colorScheme.primary
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(enabled = !downloading) { onDownload() }
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                    .height(48.dp),
            ) {
                // The accent bar is anchored to the left and grows with the download progress,
                // so the button itself is the progress indicator.
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(MiuixTheme.colorScheme.primary),
                )
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.button,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
                )
            }
        }
    }
}
