package dev.cdb.cli.check

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.FindText
import dev.cdb.cli.draftWith
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.TapTargetInput
import dev.cdb.cli.gesture.tapPointOption
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.window.WINDOW_FLAG
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.tree.Point

private const val VALUE_FLAG = "--value"

internal class FindCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "find") {
    private val text by argument(help = FindText.textHelp(TAP_FLAGS.selector.contains)).optional()
    private val targetOptions by ElementTargetOptions(FindText.TAG_HELP, FindText.INDEX_OPTION_HELP)
    private val point by tapPointOption(TAP_FLAGS.at, FindText.AT_OPTION_HELP)
    private val isValueOnly by option(VALUE_FLAG, help = FindText.VALUE_OPTION_HELP).flag()
    private val window by windowOption()

    override fun help(context: Context): String = FindText.HELP

    override fun helpEpilog(context: Context): String = FindText.EXAMPLE

    override fun run() {
        checkUsage()
        val answer =
            when (val request = requestOrUsageError()) {
                is FindRequest.Element -> findElements(request.target)
                is FindRequest.AtPoint -> findAt(request.point)
            }
        printMatches(answer.result)
    }

    private fun findElements(target: TargetDraft): AppAnswer<CommandResult.Matches> {
        val draft = draftWith(target) { resolved -> Command.Find(resolved, window) }
        return answerOrExit<CommandResult.Matches>(runner.runIfSupported(options.app, draft))
    }

    private fun findAt(point: TapTarget.At): AppAnswer<CommandResult.Matches> {
        val tree = answerOrExit<CommandResult.TreeResult>(runner.run(options.app, Command.Dump(window)))
        if (!tree.result.isComplete) echo(CliText.PARTIAL_TREE, err = true)
        return answerOrExit(matchesAt(tree, Point(point.x, point.y), WINDOW_FLAG))
    }

    private fun printMatches(matches: CommandResult.Matches) {
        if (options.json) {
            echo(CommandResultCodec.encode(matches))
            return
        }
        val lines = if (isValueOnly) valueLines(matches.nodes) else findLines(matches.nodes)
        terminal.rawPrint(lines.joinToString(separator = "") { line -> "$line\n" })
    }

    private fun requestOrUsageError(): FindRequest =
        when (val choice = chooseFindRequest(TapTargetInput(targetOptions.selector(text), point, null), FIND_FLAGS)) {
            is FindRequestChoice.Chosen -> choice.request
            is FindRequestChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }

    private fun checkUsage() {
        if (!isValueOnly || !options.json) return
        throw UsageError(FindText.VALUE_WITH_JSON).apply { context = currentContext }
    }
}
