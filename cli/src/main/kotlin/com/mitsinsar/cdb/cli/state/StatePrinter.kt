package com.mitsinsar.cdb.cli.state

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun statePrintout(
    result: CommandResult.States,
    selection: StateSelection,
    app: String,
): StatePrintout {
    if (result.states.isEmpty()) return StatePrintout(emptyList(), listOf(StateText.noState(app)), ExitCode.DONE)
    val failed = result.states.filterIsInstance<AppState.Failed>()
    val read = result.states.filterIsInstance<AppState.Read>()
    val failureLines = failed.map { state -> StateFailureText.couldNotRead(state, app) }
    return StatePrintout(valueLines(read, selection), failureLines, exitCodeOf(failed))
}

internal fun stateJson(result: CommandResult.States): JsonObject =
    jsonObjectOf(
        "states" to JsonArray(result.states.map(::stateJsonOf)),
        "hasHooks" to JsonBoolean(result.hasHooks),
    )

private fun valueLines(
    states: List<AppState.Read>,
    selection: StateSelection,
): List<String> =
    when (selection) {
        StateSelection.All -> alignedLines(states.map { state -> listOf(state.name, state.value.toJsonText()) })
        is StateSelection.Named -> states.map { state -> state.value.toJsonText() }
    }

private fun exitCodeOf(failed: List<AppState.Failed>): ExitCode {
    if (failed.isEmpty()) return ExitCode.DONE
    return ExitCode.CHECK_FAILED
}

private fun stateJsonOf(state: AppState): JsonObject =
    when (state) {
        is AppState.Read -> jsonObjectOf("name" to JsonString(state.name), "value" to state.value)
        is AppState.Failed -> jsonObjectOf("name" to JsonString(state.name), "error" to errorJsonOf(state))
    }

private fun errorJsonOf(state: AppState.Failed): JsonString = JsonString(StateFailureText.ending(state.failure))
