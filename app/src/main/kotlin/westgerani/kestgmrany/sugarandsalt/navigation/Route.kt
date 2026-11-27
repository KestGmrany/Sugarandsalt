package westgerani.kestgmrany.sugarandsalt.navigation

import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Main : Route

    @Serializable
    data class ModelDetail(val id: String) : Route

    @Serializable
    data object NcnnSettings : Route

    @Serializable
    data object OnnxSettings : Route

    @Serializable
    data class Tool(val id: String) : Route

    @Serializable
    data object Background : Route

    @Serializable
    data object About : Route

    @Serializable
    data object ThemeSettings : Route
}
