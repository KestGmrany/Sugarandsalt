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

package westgerani.kestgmrany.sugarandsalt.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme
import westgerani.kestgmrany.sugarandsalt.ui.pages.processing.ProcessingListPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.onnx.diagnostics.DiagnosticsLogPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.onnx.diagnostics.LogViewPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.home.HomePage
import westgerani.kestgmrany.sugarandsalt.ui.pages.models.ModelPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.about.AboutPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.onnx.OnnxModelSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.onnx.OnnxSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.processing.ProcessingSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.SettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.settings.theme.ThemeSettingsPage
import westgerani.kestgmrany.sugarandsalt.ui.pages.about.ThirdPartyLicensesPage

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator found!") }

class Navigator(
    val backStack: NavBackStack,
) {

    fun push(key: NavKey) {
        if (key !in backStack) {
            backStack.add(key)
        }
    }

    fun replace(key: NavKey) {
        if (backStack.isNotEmpty()) {
            backStack[backStack.lastIndex] = key
        } else {
            backStack.add(key)
        }
    }

    fun pop() {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    fun popUntil(predicate: (NavKey) -> Boolean) {
        while (backStack.size > 1 && !predicate(backStack.last())) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun current() = backStack.lastOrNull()

    fun backStackSize() = backStack.size
}

@Composable
internal fun AppNavHost(
    backStack: NavBackStack,
    navigator: Navigator,
    transition: NavTransition,
    effects: NavDisplayEffects,
    swipeBackDirection: NavSwipeDirection,
    padding: PaddingValues,
) {

    val expansionTransition = NavTransitions.expansion(
        containerColor = MiuixTheme.colorScheme.surface,
    )

    NavDisplay(
        backStack = backStack,
        onBack = { navigator.pop() },
        transition = transition,
        effects = effects,
    ) {
        entry<Route.Main>(
            transition = expansionTransition,
            swipeDismiss = NavSwipeDirection.None,
        ) {
            HomePage(padding = padding)
        }
        entry<Route.Models>(swipeDismiss = swipeBackDirection) {
            ModelPage(padding = padding)
        }
        entry<Route.Settings>(swipeDismiss = swipeBackDirection) {
            SettingsPage(padding = padding)
        }
        entry<Route.OnnxSettings>(swipeDismiss = swipeBackDirection) {
            OnnxSettingsPage(padding = padding)
        }
        entry<Route.OnnxModelSettings>(swipeDismiss = swipeBackDirection) {
            OnnxModelSettingsPage(padding = padding)
        }
        entry<Route.About>(swipeDismiss = swipeBackDirection) {
            AboutPage(padding = padding)
        }
        entry<Route.ThemeSettings>(swipeDismiss = swipeBackDirection) {
            ThemeSettingsPage(padding = padding)
        }
        entry<Route.ProcessingSettings>(swipeDismiss = swipeBackDirection) {
            ProcessingSettingsPage(padding = padding)
        }
        entry<Route.ThirdPartyLicenses>(swipeDismiss = swipeBackDirection) {
            ThirdPartyLicensesPage(padding = padding)
        }
        entry<Route.DiagnosticsLog>(swipeDismiss = swipeBackDirection) {
            DiagnosticsLogPage(padding = padding)
        }
        entry<Route.LogView>(swipeDismiss = swipeBackDirection) { route ->
            LogViewPage(name = route.name, padding = padding)
        }
        entry<Route.ImageList>(
            transition = expansionTransition,
            swipeDismiss = NavSwipeDirection.None,
        ) {
            ProcessingListPage(padding = padding)
        }
    }
}
