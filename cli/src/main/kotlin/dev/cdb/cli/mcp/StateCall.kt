package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.labelOf
import dev.cdb.cli.state.stateJson
import dev.cdb.cli.state.statePrintout
import dev.cdb.cli.state.stateSelectionOf
import dev.cdb.cli.text.LINE_BREAK
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.StateRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.StateSelection
import dev.cdb.protocol.response.CommandResult

internal class StateCall(
    private val runner: CommandRunner,
) {
    fun state(request: StateRequest): ToolAnswer {
        val selection = stateSelectionOf(request.name)
        val outcome = runner.runIfSupported(request.app, Command.ReadState(selection))
        return typedOutcomeOf<CommandResult.States>(outcome).toAnswer { answer -> stateAnswer(answer, selection) }
    }

    private fun stateAnswer(
        answer: AppAnswer<CommandResult.States>,
        selection: StateSelection,
    ): ToolAnswer {
        val printout = statePrintout(answer.result, selection, labelOf(answer.app))
        return succeeded(printout.stdout.joinToString(LINE_BREAK), stateJson(answer.result), printout.stderr)
    }
}
