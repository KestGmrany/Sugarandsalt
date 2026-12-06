package westgerani.kestgmrany.sugarandsalt.navigation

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
    data class ProfileDetail(val name: String) : Route
}
