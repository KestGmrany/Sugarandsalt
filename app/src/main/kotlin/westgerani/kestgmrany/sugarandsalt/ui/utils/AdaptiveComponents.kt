/*
 * Copyright 2026 KestGmrany
 * Portions derived from Miuix (https://github.com/compose-miuix-ui/miuix),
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

package westgerani.kestgmrany.sugarandsalt.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.GlassShadows
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import top.yukonga.miuix.kmp.glass.GlassMotion

@Composable
fun GlassTipIconButton(
    onClick: () -> Unit,
    tooltip: String,
    size: Dp = GlassTopAppBarDefaults.ButtonSize,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val pressTint = GlassTopAppBarDefaults.buttonPressedOverlay()
    TooltipBox(text = tooltip) {
        Box(
            modifier = Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = enabled
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
        ) {
            val slotProgress = LocalTopBarButtonProgress.current
            val density = LocalDensity.current
            val shadowOutsets = remember(density) { with(density) { barTransitionOutsets(GlassShadows.Regular) } }
            val toggleModifier = if (slotProgress != null) {
                Modifier.graphicsLayer {
                    val value = slotProgress.value.coerceIn(0f, 1f)
                    val scale = GlassMotion.NAV_HIDE_SCALE + (1f - GlassMotion.NAV_HIDE_SCALE) * value
                    scaleX = scale
                    scaleY = scale
                    val blur = ((1f - value) * GlassMotion.NAV_HIDE_BLUR_DP).dp.toPx()
                    renderEffect = if (blur > 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
                    outsets = if (value < 1f) shadowOutsets else LayerOutsets.Zero
                }
            } else {
                Modifier
            }
            GlassIconButton(
                onClick = { if (enabled) onClick() },
                backdrop = backdrop,
                size = size,
                modifier = modifier.then(toggleModifier),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(if (pressed) pressTint else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun TooltipIconButton(
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundColor: Color = Color.Unspecified,
    cornerRadius: Dp = IconButtonDefaults.CornerRadius,
    content: @Composable () -> Unit,
) {
    TooltipBox(text = tooltip, modifier = modifier) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            backgroundColor = backgroundColor,
            cornerRadius = cornerRadius,
            content = content,
        )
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
}


/**
 * Miuix's GlassTopAppBar button-slot toggle (copied because the original is private to
 * Miuix's GlassTopAppBar). Mirrors `showAlternateButtons`: the slot fades with a spring-driven
 * alpha and reserves outsets for the self-blur, while GlassTipIconButton applies the scale
 * (0.6 -> 1) and self-blur (18dp -> 0) itself. The leaving slot keeps its layout space so the
 * bar does not jump, and taps during the swap are swallowed.
 */
@Composable
fun ToggleTopBarButtonSlot(
    showAlternate: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    regular: @Composable () -> Unit,
    alternate: @Composable () -> Unit,
) {
    Box(
        modifier = modifier,
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        TopBarButtonVisibility(visible = visible && !showAlternate, alignEnd = alignEnd) { regular() }
        TopBarButtonVisibility(visible = visible && showAlternate, alignEnd = alignEnd) { alternate() }
    }
}

/**
 * Single top-bar button slot that fades in and out with Miuix's glass visibility motion, the same
 * one [ToggleTopBarButtonSlot] uses. Keeps the button's layout space while leaving so the bar
 * does not jump, and swallows taps during the swap.
 */
@Composable
fun TopBarButtonSlot(
    visible: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TopBarButtonVisibility(visible = visible, alignEnd = alignEnd, modifier = modifier, content = content)
}

@Composable
private fun TopBarButtonVisibility(
    visible: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pressGuard = rememberVisibilityPressGuard(visible)
    val transition = updateTransition(visible, label = "topBarButtonVisibility")
    val progress = transition.animateFloat(
        transitionSpec = { GlassMotion.navShowHide() },
        label = "topBarButtonProgress",
    ) { if (it) 1f else 0f }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.then(
            if (visible) {
                Modifier.zIndex(1f)
            } else {
                Modifier
                    .layout { measurable, constraints ->
                        val child = measurable.measure(constraints)
                        layout(constraints.minWidth, child.height) {
                            child.placeRelative(if (alignEnd) constraints.minWidth - child.width else 0, 0)
                        }
                    }
                    .focusProperties { canFocus = false }
            },
        ),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val density = LocalDensity.current
        val shadow = GlassShadows.Regular
        val bounds = remember(density, shadow) { with(density) { barTransitionOutsets(shadow) } }
        Box(
            pressGuard.graphicsLayer {
                alpha = progress.value.coerceIn(0f, 1f)
                outsets = if (alpha < 1f) bounds else LayerOutsets.Zero
            },
        ) {
            CompositionLocalProvider(LocalTopBarButtonProgress provides progress, content = content)
        }
    }
}

/** Progress of the enclosing toggle slot, read by GlassTipIconButton to scale and blur itself. */
internal val LocalTopBarButtonProgress = compositionLocalOf<State<Float>?> { null }

/** Mirrors Miuix's press guard: ignore presses that started before the slot changed. */
@Composable
private fun rememberVisibilityPressGuard(visible: Boolean): Modifier {
    val visibleSession by rememberUpdatedState(remember(visible) { if (visible) Any() else null })
    return remember {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                var pressSession: Any? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.none { it.previousPressed }) pressSession = visibleSession
                    if (pressSession == null || pressSession !== visibleSession) {
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        }
    }
}

/** Copy of Miuix's internal bar transition outsets (shadow reach plus self-blur). */
private fun Density.barTransitionOutsets(shadow: GlassShadow?): LayerOutsets {
    val bounds = popupShadowOutsets(shadow)
    val blur = GlassMotion.NAV_HIDE_BLUR_DP.dp
    return LayerOutsets(
        left = bounds.left + blur,
        top = bounds.top + blur,
        right = bounds.right + blur,
        bottom = bounds.bottom + blur,
    )
}

/** Copy of Miuix's internal popup shadow outsets. */
private fun Density.popupShadowOutsets(shadow: GlassShadow?): LayerOutsets {
    if (shadow == null) return LayerOutsets.Zero
    val sourceScale = density / GlassDefaults.SourceDensity
    val reach = (shadow.radius * sourceScale).coerceAtLeast(1f)
    val x = shadow.offsetX * sourceScale
    val y = shadow.offsetY * sourceScale
    return LayerOutsets(
        left = (reach - x).coerceAtLeast(0f).toDp(),
        top = (reach - y).coerceAtLeast(0f).toDp(),
        right = (reach + x).coerceAtLeast(0f).toDp(),
        bottom = (reach + y).coerceAtLeast(0f).toDp(),
    )
}
