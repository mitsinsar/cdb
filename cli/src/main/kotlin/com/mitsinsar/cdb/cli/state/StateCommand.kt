package com.mitsinsar.cdb.cli.state

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.StateSelection
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class StateCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "state") {
    private val name by argument(help = StateText.NAME_HELP).optional()

    override fun help(context: Context): String = StateText.HELP

    override fun helpEpilog(context: Context): String = StateText.EXAMPLE

    override fun run() {
        if (name?.isEmpty() == true) throw UsageError(StateText.EMPTY_NAME).apply { context = currentContext }
        val selection = stateSelectionOf(name)
        val outcome = runner.runIfSupported(options.app, Command.ReadState(selection))
        val answer = answerOrExit<CommandResult.States>(outcome)
        val printout = statePrintout(answer.result, selection, labelOf(answer.app))
        print(printout, answer.result)
        if (printout.exitCode != ExitCode.DONE) throw ProgramResult(printout.exitCode.value)
    }

    private fun print(
        printout: StatePrintout,
        result: CommandResult.States,
    ) {
        if (options.json) echo(stateJson(result).toJsonText()) else printout.stdout.forEach(::echo)
        printout.stderr.forEach { line -> echo(line, err = true) }
    }
}

internal fun stateSelectionOf(name: String?): StateSelection = name?.let(StateSelection::Named) ?: StateSelection.All
