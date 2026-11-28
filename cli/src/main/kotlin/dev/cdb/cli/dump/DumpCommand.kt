package dev.cdb.cli.dump

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class DumpCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "dump") {
    private val window by windowOption()

    override fun help(context: Context): String = CliText.DUMP_HELP

    override fun helpEpilog(context: Context): String = CliText.DUMP_EXAMPLE

    override fun run() {
        val tree = answerOrExit<CommandResult.TreeResult>(runner.run(options.app, Command.Dump(window))).result
        if (lacksTestTags(tree)) echo(CliText.TEST_TAGS_UNAVAILABLE, err = true)
        printResult(tree)
    }

    private fun lacksTestTags(tree: CommandResult.TreeResult): Boolean = !tree.hasTestTags && tree.windows.isNotEmpty()

    private fun printResult(tree: CommandResult.TreeResult) {
        if (options.json) {
            echo(CommandResultCodec.encode(tree))
            return
        }
        if (tree.windows.isNotEmpty()) echo(printTree(tree))
    }
}
