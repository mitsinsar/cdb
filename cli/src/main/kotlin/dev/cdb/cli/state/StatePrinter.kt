package dev.cdb.cli.state

import dev.cdb.cli.ExitCode
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.cli.text.alignedLines
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.StateSelection
import dev.cdb.protocol.response.AppState
import dev.cdb.protocol.response.CommandResult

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
