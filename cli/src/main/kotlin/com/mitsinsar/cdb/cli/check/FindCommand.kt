package com.mitsinsar.cdb.cli.check

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.FindText
import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.gesture.TAP_FLAGS
import com.mitsinsar.cdb.cli.gesture.tapPointOption
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.window.WINDOW_FLAG
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.tree.Point

private const val VALUE_FLAG = "--value"

internal class FindCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "find") {
    private val text by argument(help = FindText.textHelp(TAP_FLAGS.selector.contains)).optional()
    private val targetOptions by ElementTargetOptions(FindText.TAG_HELP, FindText.INDEX_OPTION_HELP, FindText.MARK_HELP)
    private val point by tapPointOption(TAP_FLAGS.at, FindText.AT_OPTION_HELP)
    private val isValueOnly by option(VALUE_FLAG, help = FindText.VALUE_OPTION_HELP).flag()
    private val window by windowOption()

    override fun help(context: Context): String = FindText.HELP

    override fun helpEpilog(context: Context): String = FindText.EXAMPLE

    override fun run() {
        checkUsage()
        val answer =
            when (val kind = kindOrUsageError()) {
                is FindKind.Element -> findElements(kind.target)
                is FindKind.AtPoint -> findAt(kind.point)
            }
        printMatches(answer.result)
    }

    private fun findElements(target: TargetDraft): AppAnswer<CommandResult.Matches> {
        val draft = draftWith(target) { resolved -> Command.Find(resolved, window) }
        return answerOrExit<CommandResult.Matches>(runner.runIfSupported(options.app, draft))
    }

    private fun findAt(point: TapTarget.At): AppAnswer<CommandResult.Matches> {
        val tree = answerOrExit<CommandResult.TreeResult>(runner.run(options.app, Command.Dump(window)))
        partialTreeNoteOf(tree.result)?.let { note -> echo(note, err = true) }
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

    private fun kindOrUsageError(): FindKind =
        when (val choice = chooseFindRequest(targetOptions.input(text, point), TAP_FLAGS)) {
            is FindRequestChoice.Chosen -> choice.kind
            is FindRequestChoice.Invalid -> throw UsageError(choice.problem).apply { context = currentContext }
        }

    private fun checkUsage() {
        if (!isValueOnly || !options.json) return
        throw UsageError(FindText.VALUE_WITH_JSON).apply { context = currentContext }
    }
}
