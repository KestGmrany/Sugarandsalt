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

package westgerani.kestgmrany.sugarandsalt.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Persists the processing list as a plain list of image URI strings so the list
 * survives process death. Bitmaps are deliberately not persisted: they are decoded
 * on demand from the URI.
 */
object ProcessingListStore {

    private const val PREFS_NAME = "processing_list"
    private const val KEY_URIS = "uris"

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val uriListSerializer = ListSerializer(String.serializer())

    fun loadUris(context: Context): List<String> {
        val text = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_URIS, null)
            ?: return emptyList()
        return runCatching {
            json.decodeFromString(uriListSerializer, text)
        }.getOrDefault(emptyList())
    }

    fun saveUris(context: Context, uris: List<String>) {
        try {
            val text = json.encodeToString(uriListSerializer, uris)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_URIS, text)
                .apply()
        } catch (_: Throwable) {
        }
    }
}
