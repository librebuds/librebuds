// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.automation

import android.content.Context
import android.content.Intent
import io.github.librebuds.state.AppPreferences
import io.github.librebuds.state.BudsRepository
import io.github.librebuds.state.BudsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Tells automation apps when a value in [stateExtras] changed; other state updates send nothing. */
class AutomationBroadcaster(
    context: Context,
    private val repository: BudsRepository,
    private val scope: CoroutineScope,
) {
    private val context = context.applicationContext

    fun start() {
        scope.launch {
            stateChanges(repository.state).collect { extras ->
                sendAutomation(context, ACTION_STATE, extras + (EXTRA_TRIGGER to TRIGGER_CHANGE))
            }
        }
    }
}

/** A connect reads its values one by one, starting from the last known ones; this long without a change is one state. */
const val SETTLE_MILLIS = 500L

/** [stateExtras] each time they changed and settled. The value at the start is where this process begins, not a change. */
@OptIn(FlowPreview::class)
fun stateChanges(states: StateFlow<BudsState>): Flow<Map<String, Any>> = flow {
    emit(stateExtras(states.value))
    emitAll(states.map(::stateExtras).distinctUntilChanged().debounce(SETTLE_MILLIS))
}.distinctUntilChanged().drop(1)

/**
 * Sends one automation broadcast, or nothing while the user has automation off. It is implicit:
 * Tasker's "Intent Received" registers at run time and cannot receive a broadcast aimed at a component.
 */
fun sendAutomation(context: Context, action: String, extras: Map<String, Any>) {
    if (!AppPreferences(context).automationEnabled) return
    val intent = Intent(action)
    extras.forEach { (name, value) ->
        when (value) {
            is Boolean -> intent.putExtra(name, value)
            is Int -> intent.putExtra(name, value)
            else -> intent.putExtra(name, value.toString())
        }
    }
    context.sendBroadcast(intent)
}
