package dev.cdb.cli.check

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.FindText
import dev.cdb.cli.gesture.TAP_FLAGS
import dev.cdb.cli.gesture.tapTargetOrUsageError
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

private const val VALUE_FLAG = "--value"

internal class FindCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "find") {
    private val text by argument(help = FindText.textHelp(TAP_FLAGS.selector.contains)).optional()
    private val targetOptions by ElementTargetOptions(FindText.TAG_HELP, FindText.INDEX_OPTION_HELP)
    private val isValueOnly by option(VALUE_FLAG, help = FindText.VALUE_OPTION_HELP).flag()
    private val window by windowOption()

    override fun help(context: Context): String = FindText.HELP

    override fun helpEpilog(context: Context): String = FindText.EXAMPLE

    override fun run() {
        checkUsage()
        val target = tapTargetOrUsageError(targetOptions.choice(text))
        val outcome = runner.runIfSupported(options.app, Command.Find(target, window))
        val answer = answerOrExit<CommandResult.Matches>(outcome)
        if (options.json) {
            echo(CommandResultCodec.encode(answer.result))
            return
        }
        val lines = if (isValueOnly) valueLines(answer.result.nodes) else findLines(answer.result.nodes)
        terminal.rawPrint(lines.joinToString(separator = "") { line -> "$line\n" })
    }

    private fun checkUsage() {
        if (!isValueOnly || !options.json) return
        throw UsageError(FindText.VALUE_WITH_JSON).apply { context = currentContext }
    }
}
