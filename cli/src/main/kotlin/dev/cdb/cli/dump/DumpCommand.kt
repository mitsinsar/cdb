package dev.cdb.cli.dump

import com.github.ajalt.clikt.core.Context
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.MissText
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
        val answer = answerOrExit<CommandResult.TreeResult>(runner.run(options.app, Command.Dump(window)))
        if (lacksTestTags(answer.result)) echo(CliText.TEST_TAGS_UNAVAILABLE, err = true)
        if (!answer.result.isComplete) echo(CliText.PARTIAL_TREE, err = true)
        if (options.json) {
            echo(CommandResultCodec.encode(answer.result))
            return
        }
        printText(answer)
    }

    private fun lacksTestTags(tree: CommandResult.TreeResult): Boolean = !tree.hasTestTags && tree.windows.isNotEmpty()

    private fun printText(answer: AppAnswer<CommandResult.TreeResult>) {
        if (answer.result.windows.isEmpty()) {
            echo(MissText.noWindowShowing(CliText.appLabel(answer.app.name, answer.app.pid)), err = true)
            return
        }
        echo(printTree(answer.result))
    }
}
