// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.SystemClock
import io.github.librebuds.LibreBudsApp
import io.github.librebuds.state.AppPreferences
import io.github.librebuds.state.LinkState
import io.github.librebuds.state.SettingChange
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Commands from Tasker and similar apps. It has to be exported, so any installed app can send them:
 * everything is ignored until the user turns automation on, and every value is checked.
 *
 * The broadcast may have started this process with no link to the earbuds yet. It then waits a moment
 * for the usual connect ([linkWaitMillis]) and otherwise reports `not_connected`; it never starts the
 * connection service itself, which Android refuses from the background in most cases.
 */
class AutomationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!AppPreferences(context).automationEnabled) return
        val request = parseRequest(intent.action) { name -> extra(intent, name) } ?: return
        val app = LibreBudsApp.from(context)
        val pending = goAsync()
        // The controller is confined to the main thread, like the app scope it runs on.
        app.appScope.launch {
            try {
                handle(app, request)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(app: LibreBudsApp, request: AutomationRequest) {
        val deadline = SystemClock.elapsedRealtime() + ANSWER_MILLIS
        if (request !is AutomationRequest.Invalid) awaitLink(app)
        // Not every model reports a change of the worn state by itself. Kept short: a connect that is still
        // reading its settings must not hold up the answer.
        if (request == AutomationRequest.GetState) withTimeoutOrNull(WORN_MILLIS) { app.repository.refreshInEar() }
        val state = app.repository.state.value
        when (request) {
            AutomationRequest.GetState -> sendAutomation(app, ACTION_STATE, stateExtras(state) + (EXTRA_TRIGGER to TRIGGER_REQUEST))
            is AutomationRequest.Command -> {
                val reason = refusal(request, state, app.profile(state.profileId))
                    ?: withTimeoutOrNull(deadline - SystemClock.elapsedRealtime()) { send(app, request) }
                        // Out of time: the change may still arrive, and a state broadcast follows if it does.
                        .let { result -> if (result == null) REASON_NO_REPLY else result.exceptionOrNull()?.let(::failureReason) }
                app.eventLog.record(TAG, "${request.command}: ${reason ?: "ok"}")
                sendAutomation(app, ACTION_RESULT, resultExtras(request.command, reason))
            }
        }
    }

    private suspend fun awaitLink(app: LibreBudsApp) {
        val states = app.repository.state
        val processAge = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
        withTimeoutOrNull(linkWaitMillis(states.value.link, processAge)) {
            states.first { it.link == LinkState.CONNECTED || it.link == LinkState.TAKEN_OVER }
        }
    }

    private suspend fun send(app: LibreBudsApp, request: AutomationRequest.Command): Result<*> = when (request) {
        is AutomationRequest.SetNoiseControl -> app.repository.setAnc(request.mode.anc)
        is AutomationRequest.SetLowLatency -> app.repository.apply(SettingChange.LowLatencyChange(request.enabled))
        is AutomationRequest.Invalid -> error("refused earlier")
    }

    /** The raw extra, or null when another app put something there that cannot even be read. */
    @Suppress("DEPRECATION") // The type is the sender's choice; Bundle has no other way to ask for "whatever it is".
    private fun extra(intent: Intent, name: String): Any? = try {
        intent.extras?.get(name)
    } catch (e: RuntimeException) {
        null
    }

    private companion object {
        const val TAG = "Automation"

        /** The whole answer, below the 10 s Android allows a receiver for a foreground broadcast. */
        const val ANSWER_MILLIS = 9_000L

        /** How long a state request waits for the worn state before it answers with the last known one. */
        const val WORN_MILLIS = 1_500L
    }
}
