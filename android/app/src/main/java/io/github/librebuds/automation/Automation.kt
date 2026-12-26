// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.automation

import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.state.BudsState
import io.github.librebuds.state.LinkState
import io.github.librebuds.ui.UiError
import io.github.librebuds.ui.model.NoiseControlMode
import io.github.librebuds.ui.model.listedModes
import io.github.librebuds.ui.toUiError

// The names below are a public interface, documented in the README: people's Tasker profiles depend on
// them. Extra names stay lower case with underscores, so Tasker offers them unchanged as %variables.

/** Broadcasts [AutomationReceiver] takes. */
const val ACTION_SET_NOISE_CONTROL = "io.github.librebuds.automation.SET_NOISE_CONTROL"
const val ACTION_SET_LOW_LATENCY = "io.github.librebuds.automation.SET_LOW_LATENCY"
const val ACTION_GET_STATE = "io.github.librebuds.automation.GET_STATE"

/** Broadcasts the app sends, all through [sendAutomation]. */
const val ACTION_STATE = "io.github.librebuds.automation.STATE"
const val ACTION_RESULT = "io.github.librebuds.automation.RESULT"

const val EXTRA_NOISE_CONTROL = "noise_control"
const val EXTRA_LOW_LATENCY = "low_latency"

/** Why a state was sent: [TRIGGER_CHANGE] or [TRIGGER_REQUEST]. */
const val EXTRA_TRIGGER = "trigger"
const val TRIGGER_CHANGE = "change"
const val TRIGGER_REQUEST = "request"

const val COMMAND_SET_NOISE_CONTROL = "set_noise_control"
const val COMMAND_SET_LOW_LATENCY = "set_low_latency"

private val MODE_NAMES = mapOf(
    "off" to NoiseControlMode.OFF,
    "noise_cancellation" to NoiseControlMode.NOISE_CANCELLATION,
    "awareness" to NoiseControlMode.AWARENESS,
)

sealed interface AutomationRequest {
    data object GetState : AutomationRequest

    /** A request that ends in a result broadcast naming [command]. */
    sealed interface Command : AutomationRequest {
        val command: String
    }

    data class SetNoiseControl(val mode: NoiseControlMode) : Command {
        override val command get() = COMMAND_SET_NOISE_CONTROL
    }

    data class SetLowLatency(val enabled: Boolean) : Command {
        override val command get() = COMMAND_SET_LOW_LATENCY
    }

    /** A known command with a missing or unusable value. */
    data class Invalid(override val command: String) : Command
}

/** The request in a broadcast, or null when [action] is not one of ours. [extra] may return anything another app put there. */
fun parseRequest(action: String?, extra: (String) -> Any?): AutomationRequest? = when (action) {
    ACTION_GET_STATE -> AutomationRequest.GetState
    ACTION_SET_NOISE_CONTROL -> MODE_NAMES[text(extra(EXTRA_NOISE_CONTROL))]?.let(AutomationRequest::SetNoiseControl)
        ?: AutomationRequest.Invalid(COMMAND_SET_NOISE_CONTROL)
    // Tasker sends true and false as a boolean, on and off as text.
    ACTION_SET_LOW_LATENCY -> when (extra(EXTRA_LOW_LATENCY).let { it as? Boolean ?: text(it) }) {
        true, "true", "on" -> AutomationRequest.SetLowLatency(true)
        false, "false", "off" -> AutomationRequest.SetLowLatency(false)
        else -> AutomationRequest.Invalid(COMMAND_SET_LOW_LATENCY)
    }
    else -> null
}

private fun text(value: Any?): String? = (value as? String)?.trim()?.lowercase()

/** Why [request] must not be sent to the earbuds, or null when it may: only to a live link, and only what [profile] lists. */
fun refusal(request: AutomationRequest.Command, state: BudsState, profile: Profile): String? {
    if (request is AutomationRequest.Invalid) return "invalid_value"
    if (!state.isConnected) return "not_connected"
    val supported = when (request) {
        is AutomationRequest.SetNoiseControl -> request.mode in listedModes(profile)
        is AutomationRequest.SetLowLatency -> profile.supports("lowLatency") && "lowLatency" !in state.settings.unsupported
        is AutomationRequest.Invalid -> false
    }
    return if (supported) null else "not_supported"
}

/** The result reason for a command the earbuds did not carry out. */
fun failureReason(error: Throwable): String {
    if (error is UnsupportedOperationException) return "not_supported"
    return when (error.toUiError()) {
        UiError.REJECTED, UiError.NOT_IN_CASE -> "rejected"
        UiError.NOT_CONNECTED -> "not_connected"
        UiError.NO_REPLY -> REASON_NO_REPLY
        UiError.UNKNOWN -> "unknown"
    }
}

const val REASON_NO_REPLY = "no_reply"

/** The extras of [ACTION_RESULT]; a null [reason] means the earbuds confirmed the change. */
fun resultExtras(command: String, reason: String?): Map<String, Any> = buildMap {
    put("command", command)
    put("result", if (reason == null) "ok" else "error")
    if (reason != null) put("reason", reason)
}

/**
 * The extras of [ACTION_STATE]: strings, whole numbers and booleans only. Values not known are left
 * out, and all of them while not connected: the state then still holds the last known ones.
 * Any app may receive these, so never add the address, the serial number or the user-given name.
 */
fun stateExtras(state: BudsState): Map<String, Any> = buildMap {
    put("connected", state.isConnected)
    if (!state.isConnected) return@buildMap
    fun known(name: String, value: Any?) {
        if (value != null) put(name, value)
    }
    known("model", state.device.model)
    known("battery_left", state.battery?.left)
    known("battery_right", state.battery?.right)
    known("battery_case", state.battery?.case)
    known("charging_left", state.battery?.leftCharging)
    known("charging_right", state.battery?.rightCharging)
    known("charging_case", state.battery?.caseCharging)
    val mode = NoiseControlMode.of(state.anc)
    known(EXTRA_NOISE_CONTROL, MODE_NAMES.entries.firstOrNull { it.value == mode }?.key)
    known(EXTRA_LOW_LATENCY, state.settings.lowLatency)
    known("in_ear", state.inEar)
}

/** How long a request waits for the earbuds' link before it answers without one. */
const val LINK_WAIT_MILLIS = 4_000L

/**
 * How long to wait for a link that may still come up: while connecting, and in a process this very
 * broadcast started, which has not looked for connected earbuds yet. Otherwise not at all.
 */
fun linkWaitMillis(link: LinkState, processAgeMillis: Long): Long = when (link) {
    LinkState.CONNECTING -> LINK_WAIT_MILLIS
    LinkState.DISCONNECTED -> (LINK_WAIT_MILLIS - processAgeMillis).coerceAtLeast(0)
    LinkState.CONNECTED, LinkState.TAKEN_OVER -> 0
}
