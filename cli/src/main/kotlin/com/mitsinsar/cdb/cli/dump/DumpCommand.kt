package com.mitsinsar.cdb.cli.dump

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.dialog.CLI_FILE_DIALOG_NAMES
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

private const val MIN_DEPTH = 1

internal class DumpCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "dump") {
    private val window by windowOption()
    private val isCompact by option("--compact", help = CliText.COMPACT_OPTION_HELP).flag()
    private val filter by option("--filter", help = CliText.FILTER_OPTION_HELP)
    private val maxDepth by option(
        "--max-depth",
        help = CliText.MAX_DEPTH_OPTION_HELP,
    ).int().restrictTo(min = MIN_DEPTH)

    override fun help(context: Context): String = CliText.DUMP_HELP

    override fun helpEpilog(context: Context): String = CliText.DUMP_EXAMPLE

    override fun run() {
        checkUsage()
        val answer = answerOrExit<CommandResult.TreeResult>(runner.run(options.app, Command.Dump(window)))
        (dumpWarnings(answer.result) + fileDialogHints(answer.result, CLI_FILE_DIALOG_NAMES)).forEach { note ->
            echo(note, err = true)
        }
        if (options.json) {
            echo(dumpJson(answer.result, filter).toJsonText())
            return
        }
        print(textOf(answer))
    }

    private fun checkUsage() {
        val problem = usageProblemOf(DumpFlags(isCompact, options.json, CompactOptions(filter, maxDepth))) ?: return
        throw UsageError(problem).apply { context = currentContext }
    }

    private fun textOf(answer: AppAnswer<CommandResult.TreeResult>): DumpText {
        if (isCompact) return compactDumpText(answer, CompactOptions(filter, maxDepth))
        return fullDumpText(answer)
    }

    private fun print(text: DumpText) {
        when (text) {
            is DumpText.Printed -> echo(text.text)
            is DumpText.Empty -> echo(text.warning, err = true)
        }
    }
}
