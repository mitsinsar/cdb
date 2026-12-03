package dev.cdb.agent.hooks

import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.StateSelection
import dev.cdb.protocol.response.AppState
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response.Outcome

internal class StateCommand(
    private val lookup: AppHooksLookup,
    private val edtRunner: EdtRunner,
    private val nanoTime: () -> Long,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val selection = (command as Command.ReadState).selection
        val reading = StateReading(edtRunner, StateDeadline.startingNow(nanoTime))
        return lookup.find().toOutcome { hooks, hasHooks ->
            answerFor(selection, hooks.states) { readers -> statesRead(reading.readInOrder(readers), hasHooks) }
        }
    }

    private fun answerFor(
        selection: StateSelection,
        readers: List<NamedReader>,
        statesOf: (List<NamedReader>) -> Outcome,
    ): Outcome =
        when (selection) {
            StateSelection.All -> statesOf(readers)
            is StateSelection.Named -> namedStateRead(selection.name, readers, statesOf)
        }

    private fun namedStateRead(
        name: String,
        readers: List<NamedReader>,
        statesOf: (List<NamedReader>) -> Outcome,
    ): Outcome {
        val reader =
            readers.firstOrNull { candidate -> candidate.name == name }
                ?: return hookNotFound(name, readers.map(NamedReader::name), MissingSubject.STATE)
        return statesOf(listOf(reader))
    }

    private fun statesRead(
        states: List<AppState>,
        hasHooks: Boolean,
    ): Outcome = Outcome.Success(CommandResult.States(states, hasHooks))
}
