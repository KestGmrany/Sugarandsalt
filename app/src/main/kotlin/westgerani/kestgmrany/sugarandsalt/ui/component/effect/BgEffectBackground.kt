/*
 * Copyright 2026 KestGmrany
 * Portions derived from Miuix (https://github.com/miuix-kotlin-multiplatform/miuix),
 * Copyright the Miuix authors, licensed under the Apache License, Version 2.0.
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

package westgerani.kestgmrany.sugarandsalt.ui.component.effect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.ui.theme.isInDarkTheme
import westgerani.kestgmrany.sugarandsalt.ui.utils.shouldShowSplitPane
import kotlin.math.floor

@Composable
fun BgEffectBackground(
    dynamicBackground: Boolean,
    modifier: Modifier = Modifier,
    bgModifier: Modifier = Modifier,
    isFullSize: Boolean = false,
    effectBackground: Boolean = true,
    isOs3Effect: Boolean = true,
    surfaceColor: Color = MiuixTheme.colorScheme.surface,
    customColors: List<Color>? = null,
    effectScale: () -> Float = { 1f },
    alpha: () -> Float = { 1f },
    content: @Composable (BoxScope.() -> Unit),
) {
    Box(
        modifier = modifier,
    ) {
        val surface = surfaceColor
        val deviceType = if (shouldShowSplitPane()) DeviceType.PAD else DeviceType.PHONE
        val isDarkTheme = isInDarkTheme()
        val painter = remember(isOs3Effect) { BgEffectPainter(isOs3Effect) }

        val preset = remember(deviceType, isDarkTheme, isOs3Effect, customColors) {
            if (customColors.isNullOrEmpty()) {
                BgEffectConfig.get(deviceType, isDarkTheme, isOs3Effect)
            } else {
                customConfig(customColors, isOs3Effect)
            }
        }

        val colorStage = remember { Animatable(0f) }

        LaunchedEffect(dynamicBackground, preset) {
            if (!dynamicBackground) return@LaunchedEffect
            val animatesColors = preset.colors1 !== preset.colors2 || preset.colors2 !== preset.colors3
            if (!animatesColors) return@LaunchedEffect

            var targetStage = floor(colorStage.value) + 1f
            while (isActive) {
                delay((preset.colorInterpPeriod * 500).toLong())
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .then(bgModifier)
                .bgEffectDraw(
                    painter = painter,
                    preset = preset,
                    deviceType = deviceType,
                    isDarkTheme = isDarkTheme,
                    surface = surface,
                    effectBackground = effectBackground,
                    isFullSize = isFullSize,
                    playing = dynamicBackground,
                    colorStage = { colorStage.value },
                    effectScale = effectScale,
                    alpha = alpha,
                ),
        )
        content()
    }
}

private fun customConfig(colors: List<Color>, isOs3: Boolean): BgEffectConfig.Config {
    fun pack(list: List<Color>): FloatArray {
        val out = FloatArray(16)
        for (i in 0 until 4) {
            val c = list[i % list.size]
            out[i * 4] = c.red
            out[i * 4 + 1] = c.green
            out[i * 4 + 2] = c.blue
            out[i * 4 + 3] = 1f
        }
        return out
    }
    val base = pack(colors)
    return BgEffectConfig.Config(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = base,
        colors2 = if (isOs3) pack(colors.reversed()) else base,
        colors3 = if (isOs3) pack(colors.drop(1) + colors.take(1)) else base,
        colorInterpPeriod = if (isOs3) 6f else 100f,
        lightOffset = 0.05f,
        saturateOffset = 0.15f,
        pointOffset = if (isOs3) 0.2f else 0.1f,
    )
}
