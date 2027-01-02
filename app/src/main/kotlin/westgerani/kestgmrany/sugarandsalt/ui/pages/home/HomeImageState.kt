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

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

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
    /** Byte size of the picked source file, when the provider reports one. */
    var originalBytes by mutableStateOf<Long?>(null)
    /** Encoded size of the processed image, cached per (bitmap, format, quality). */
    var resultBytes by mutableStateOf<Long?>(null)
    var resultBytesKey by mutableStateOf<String?>(null)
}

val LocalHomeImageState = staticCompositionLocalOf { HomeImageState() }
