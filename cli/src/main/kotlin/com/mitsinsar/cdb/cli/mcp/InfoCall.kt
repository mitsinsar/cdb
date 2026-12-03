package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.info.InfoJson
import com.mitsinsar.cdb.cli.info.InfoPrinter
import com.mitsinsar.cdb.cli.info.processViewOf
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.InfoRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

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
