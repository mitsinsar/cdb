package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.protocol.response.AppState
import com.mitsinsar.cdb.protocol.response.StateFailure

internal class StateReading(
    private val edtRunner: EdtRunner,
    private val deadline: StateDeadline,
) {
    // An abandoned reader still holds the UI thread, so every later step would wait out the full timeout behind it.
    fun readInOrder(readers: List<NamedReader>): List<AppState> {
        val states = mutableListOf<AppState>()
        for (reader in readers) {
            states.add(stateAfter(states.lastOrNull(), reader))
        }
        return states
    }

    private fun stateAfter(
        previous: AppState?,
        reader: NamedReader,
    ): AppState {
        if (deadline.hasPassed()) return AppState.Failed(reader.name, StateFailure.TimedOut(STATE_DEADLINE_MS))
        val hasTimedOut = previous is AppState.Failed && previous.failure is StateFailure.TimedOut
        if (hasTimedOut) return AppState.Failed(reader.name, StateFailure.TimedOut(edtRunner.timeoutMs))
        return read(reader)
    }

    private fun read(reader: NamedReader): AppState =
        when (val outcome = edtRunner.run { stateJsonOf(reader.reader.get(), STATE_LIMITS) }) {
            is EdtOutcome.Done -> stateOf(reader.name, outcome.value)
            EdtOutcome.TimedOut -> AppState.Failed(reader.name, StateFailure.TimedOut(edtRunner.timeoutMs))
            is EdtOutcome.Failed -> AppState.Failed(reader.name, StateFailure.Threw(hookExceptionText(outcome.error)))
        }

    private fun stateOf(
        name: String,
        json: StateJson,
    ): AppState =
        when (json) {
            is StateJson.Converted -> AppState.Read(name, json.json)
            is StateJson.OverLimit -> AppState.Failed(name, json.failure)
        }
}
