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

package westgerani.kestgmrany.sugarandsalt.net

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What the update UI is currently showing. */
sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class HaveUpdate(
        val latest: String,
        val url: String,
        val packageSize: Long?,
    ) : UpdateCheckState
    data class Failed(val reason: String) : UpdateCheckState
}

/**
 * Holds the update flow so the prompt can be raised from any screen.
 *
 * The automatic check runs once per launch and skips versions the user asked to ignore. A manual
 * check from the settings row always reports the result, ignored or not: the ignore flag only
 * suppresses the unsolicited prompt.
 */
@Stable
class UpdateController(
    private val scope: CoroutineScope,
    private val currentVersion: () -> String,
    private val ignoredVersion: () -> String,
    private val rememberIgnoredVersion: (String) -> Unit,
    private val offeredVersion: () -> String,
    private val promptCountStore: () -> Int,
    private val rememberPromptCount: (version: String, count: Int) -> Unit,
) {
    var state by mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle)
        private set

    /** True while the update dialog is on screen. */
    var showDialog by mutableStateOf(false)
        private set

    private var autoCheckDone = false

    /**
     * How many launches have shown the prompt for the version currently being offered. The
     * count is persisted, so it keeps growing across process restarts.
     */
    val promptCount: Int
        get() = if (offeredVersion() == stateVersion()) promptCountStored() else 0

    /**
     * True on the third launch for the same version: the button turns into "ignore this
     * version" from then on, and stays that way until the user accepts it or a new one appears.
     */
    val ignoreOffered: Boolean
        get() = promptCount >= IgnoreAfterLaunches

    private fun stateVersion(): String =
        (state as? UpdateCheckState.HaveUpdate)?.latest.orEmpty()

    private fun promptCountStored(): Int = promptCountStore()

    /** Runs the automatic check once per launch. */
    fun autoCheck() {
        if (autoCheckDone) return
        autoCheckDone = true
        check(silent = true, launch = true)
    }

    /**
     * Settings row tap: when the update is already known the dialog is raised straight away, so
     * the row does not show the spinner and re-fetch on every tap. Otherwise a check runs.
     */
    fun onRowClick() {
        if (state is UpdateCheckState.HaveUpdate) {
            showDialog = true
        } else {
            check(silent = false)
        }
    }

    private fun check(silent: Boolean, launch: Boolean = false) {
        if (state is UpdateCheckState.Checking) return
        state = UpdateCheckState.Checking
        val version = currentVersion()
        scope.launch {
            val result = UpdateChecker.check(version)
            when (result) {
                is UpdateCheckResult.Available -> {
                    val latest = result.latest
                    state = UpdateCheckState.HaveUpdate(latest, result.url, result.packageSize)
                    val sameVersion = offeredVersion() == latest
                    if (!sameVersion) {
                        // A new version starts its own count from zero.
                        rememberPromptCount(latest, 0)
                    }
                    val ignored = latest == ignoredVersion()
                    if (!silent || !ignored) {
                        if (launch) {
                            // Only an automatic launch prompt advances the count, so a manual
                            // check from the settings row cannot push the button to "ignore".
                            rememberPromptCount(latest, if (sameVersion) promptCount + 1 else 1)
                        }
                        showDialog = true
                    }
                }
                is UpdateCheckResult.Latest -> state = UpdateCheckState.UpToDate
                is UpdateCheckResult.Failed -> state = UpdateCheckState.Failed(result.reason)
            }
        }
    }

    /** "Not now": just close it, the next launch prompts again. */
    fun onNotNow() {
        showDialog = false
    }

    /** "Ignore this version": stop the automatic prompt until a newer release shows up. */
    fun onIgnoreVersion() {
        showDialog = false
        val version = stateVersion()
        if (version.isNotEmpty()) rememberIgnoredVersion(version)
    }

    fun dismissDialog() {
        showDialog = false
    }

    fun onDownloadStarted() {
        showDialog = false
    }

    fun onDownloadFinished() {
        state = UpdateCheckState.Idle
        rememberPromptCount("", 0)
    }

    companion object {
        /** The third launch for the same version turns the button into "ignore this version". */
        const val IgnoreAfterLaunches = 3
    }
}
