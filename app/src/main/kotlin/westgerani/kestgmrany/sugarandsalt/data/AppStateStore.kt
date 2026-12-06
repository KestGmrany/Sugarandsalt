package westgerani.kestgmrany.sugarandsalt.data

import android.content.Context
import kotlinx.serialization.json.Json
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalePresets

object AppStateStore {

    private const val PREFS_NAME = "app_state"
    private const val KEY_STATE = "state"
    private const val DefaultTileSize = 256
    private const val DefaultTileOverlap = 16

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun load(context: Context): AppState {
        val text = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STATE, null)
            ?: return AppState()
        val state = runCatching {
            json.decodeFromString(AppState.serializer(), text)
        }.getOrDefault(AppState())
        return state.copy(
            colorMode = state.colorMode % 3,
            upscaleTileSize = state.upscaleTileSize.takeIf { it in UpscalePresets.TileSizes } ?: DefaultTileSize,
            upscaleTileOverlap = state.upscaleTileOverlap.takeIf { it in UpscalePresets.TileOverlaps } ?: DefaultTileOverlap,
            upscaleNcnnTileSize = state.upscaleNcnnTileSize.takeIf { it in UpscalePresets.TileSizes } ?: DefaultTileSize,
            upscaleNcnnTileOverlap = state.upscaleNcnnTileOverlap
                .takeIf { it in UpscalePresets.TileOverlaps } ?: DefaultTileOverlap,
        )
    }

    fun save(context: Context, state: AppState) {
        try {
            val text = json.encodeToString(AppState.serializer(), state)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STATE, text)
                .apply()
        } catch (_: Throwable) {
        }
    }
}
