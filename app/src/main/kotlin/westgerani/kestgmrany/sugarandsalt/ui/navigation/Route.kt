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

import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Main : Route

    @Serializable
    data object Models : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object NcnnSettings : Route

    @Serializable
    data object OnnxSettings : Route

    @Serializable
    data object OnnxModelSettings : Route

    @Serializable
    data object About : Route

    @Serializable
    data object ThemeSettings : Route

    @Serializable
    data object ProcessingSettings : Route

    @Serializable
    data object StorageUsage : Route

    @Serializable
    data object ThirdPartyLicenses : Route

    @Serializable
    data object DiagnosticsLog : Route

    @Serializable
    data class LogView(val name: String) : Route
}
