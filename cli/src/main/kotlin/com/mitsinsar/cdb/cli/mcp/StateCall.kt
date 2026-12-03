package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.state.stateJson
import com.mitsinsar.cdb.cli.state.statePrintout
import com.mitsinsar.cdb.cli.state.stateSelectionOf
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.StateRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.CommandResult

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
