package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.info.InfoJson
import dev.cdb.cli.info.InfoPrinter
import dev.cdb.cli.info.processViewOf
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.InfoRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

internal class InfoCall(
    private val runner: CommandRunner,
) {
    fun info(request: InfoRequest): ToolAnswer {
        val outcome = runner.runIfSupported(request.app, Command.ProcessInfo(request.threads))
        return typedOutcomeOf<CommandResult.ProcessReport>(outcome).toAnswer(::infoAnswer)
    }

    private fun infoAnswer(answer: AppAnswer<CommandResult.ProcessReport>): ToolAnswer {
        val view = processViewOf(answer.app, answer.result)
        return succeeded(InfoPrinter.text(view), InfoJson.json(view))
    }
}
