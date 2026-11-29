package dev.cdb.cli.dump

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.MissText
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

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
        if (lacksTestTags(answer.result)) echo(CliText.TEST_TAGS_UNAVAILABLE, err = true)
        if (!answer.result.isComplete) echo(CliText.PARTIAL_TREE, err = true)
        if (options.json) {
            echo(CommandResultCodec.encode(filter?.let { text -> filterTree(answer.result, text) } ?: answer.result))
            return
        }
        printText(answer)
    }

    private fun checkUsage() {
        val problem = usageProblemOf(DumpFlags(isCompact, options.json, CompactOptions(filter, maxDepth))) ?: return
        throw UsageError(problem).apply { context = currentContext }
    }

    private fun lacksTestTags(tree: CommandResult.TreeResult): Boolean = !tree.hasTestTags && tree.windows.isNotEmpty()

    private fun printText(answer: AppAnswer<CommandResult.TreeResult>) {
        if (answer.result.windows.isEmpty()) {
            echo(MissText.noWindowShowing(CliText.appLabel(answer.app.name, answer.app.pid)), err = true)
            return
        }
        if (isCompact) printCompact(answer.result) else echo(printTree(answer.result))
    }

    private fun printCompact(tree: CommandResult.TreeResult) {
        val text = printCompactTree(tree, CompactOptions(filter, maxDepth))
        if (text.isEmpty()) echo(CliText.noNodeMatches(filter.orEmpty()), err = true) else echo(text)
    }
}
