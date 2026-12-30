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

package westgerani.kestgmrany.sugarandsalt.ui.pages.home

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** One entry in the processing list. */
@Stable
class HomeImageEntry(
    val uri: Uri,
) {
    var title by mutableStateOf<String?>(null)
    var bitmap by mutableStateOf<Bitmap?>(null)
    var mimeType by mutableStateOf<String?>(null)

    companion object {
        fun fromUriString(value: String): HomeImageEntry? =
            runCatching { Uri.parse(value) }.getOrNull()?.let { HomeImageEntry(it) }
    }
}

@Stable
class HomeImageState {
    var uri by mutableStateOf<Uri?>(null)
    var bitmap by mutableStateOf<Bitmap?>(null)
    var decodedUri by mutableStateOf<Uri?>(null)
    var revealed by mutableStateOf(false)
    var processed by mutableStateOf(false)
    var mimeType by mutableStateOf<String?>(null)
    var mattingBase by mutableStateOf<Bitmap?>(null)
    var originalBitmap by mutableStateOf<Bitmap?>(null)

    /** Images shown in the processing list; the home page shows the selected one. */
    val images = mutableStateListOf<HomeImageEntry>()
}

val LocalHomeImageState = staticCompositionLocalOf { HomeImageState() }

/**
 * Requests a persistent read grant for a picked content URI so the processing list
 * can still decode it after the process is restarted. Photo picker grants are
 * temporary by default; takePersistableUriPermission keeps the access across reboots.
 */
fun persistUriPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: SecurityException) {
        // The provider may not offer persistable grants; the URI still works for this session.
    }
}
