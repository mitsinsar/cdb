package dev.cdb.agent.hooks

import dev.cdb.agent.edt.EdtOutcome
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.agent.throwableText
import dev.cdb.agent.tree.CLOSEST_LIMIT
import dev.cdb.agent.tree.rankClosest
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.StateSelection
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.AppState
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.response.StateFailure

internal class StateCommand(
    private val lookup: AppHooksLookup,
    private val edtRunner: EdtRunner,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val selection = (command as Command.ReadState).selection
        return lookup.find().toOutcome { hooks, hasHooks -> answerFor(selection, hooks.states, hasHooks) }
    }

    private fun answerFor(
        selection: StateSelection,
        readers: List<NamedReader>,
        hasHooks: Boolean,
    ): Outcome =
        when (selection) {
            StateSelection.All -> statesRead(readers, hasHooks)
            is StateSelection.Named -> namedStateRead(selection.name, readers, hasHooks)
        }

    private fun namedStateRead(
        name: String,
        readers: List<NamedReader>,
        hasHooks: Boolean,
    ): Outcome {
        val reader = readers.firstOrNull { candidate -> candidate.name == name } ?: return notFound(name, readers)
        return statesRead(listOf(reader), hasHooks)
    }

    private fun statesRead(
        readers: List<NamedReader>,
        hasHooks: Boolean,
    ): Outcome = Outcome.Success(CommandResult.States(readInOrder(readers), hasHooks))

    private fun notFound(
        name: String,
        readers: List<NamedReader>,
    ): Outcome {
        val closest = rankClosest(readers.map { reader -> reader.name }, name, CLOSEST_LIMIT)
        return Outcome.Failure(AgentError.NotFound(closest = closest, subject = MissingSubject.STATE))
    }

    // An abandoned reader still holds the UI thread, so every later step would wait out the full timeout behind it.
    private fun readInOrder(readers: List<NamedReader>): List<AppState> {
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
        val hasTimedOut = previous is AppState.Failed && previous.failure is StateFailure.TimedOut
        if (hasTimedOut) return AppState.Failed(reader.name, StateFailure.TimedOut(edtRunner.timeoutMs))
        return read(reader)
    }

    private fun read(reader: NamedReader): AppState =
        when (val outcome = edtRunner.run { stateJsonOf(reader.reader.get(), STATE_LIMITS) }) {
            is EdtOutcome.Done -> stateOf(reader.name, outcome.value)
            EdtOutcome.TimedOut -> AppState.Failed(reader.name, StateFailure.TimedOut(edtRunner.timeoutMs))
            is EdtOutcome.Failed -> AppState.Failed(reader.name, StateFailure.Threw(throwableText(outcome.error)))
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
