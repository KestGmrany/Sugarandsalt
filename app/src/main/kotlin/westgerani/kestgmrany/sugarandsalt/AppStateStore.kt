package westgerani.kestgmrany.sugarandsalt

import android.content.Context
import kotlinx.serialization.json.Json

object AppStateStore {

    private const val PREFS_NAME = "app_state"
    private const val KEY_STATE = "state"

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
        return state.copy(colorMode = state.colorMode % 3)
    }

    fun save(context: Context, state: AppState) {
        runCatching {
            val text = json.encodeToString(AppState.serializer(), state)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STATE, text)
                .apply()
        }
    }
}
