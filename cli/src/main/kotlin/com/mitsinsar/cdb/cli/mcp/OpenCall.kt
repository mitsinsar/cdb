package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.open.OpenPrinter
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.OpenRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class OpenCall(
    private val runner: CommandRunner,
) {
    fun open(request: OpenRequest): ToolAnswer {
        val target = targetOf(request) ?: return listTargets(request.app)
        val outcome = runner.runIfSupported(request.app, Command.Open(target))
        return typedOutcomeOf<CommandResult.Opened>(outcome).toAnswer { answer -> openedAnswer(answer, target) }
    }

    private fun listTargets(app: String?): ToolAnswer {
        val outcome = runner.runIfSupported(app, Command.ListRoutes)
        return typedOutcomeOf<CommandResult.Routes>(outcome).toAnswer(::routesAnswer)
    }

    private fun routesAnswer(answer: AppAnswer<CommandResult.Routes>): ToolAnswer {
        val routes = answer.result
        val text = OpenPrinter.routeLines(routes).joinToString(LINE_BREAK)
        val warnings = listOfNotNull(OpenPrinter.nothingRegisteredNote(routes, labelOf(answer.app)))
        return succeeded(text, OpenPrinter.routesJson(routes), warnings)
    }

    private fun openedAnswer(
        answer: AppAnswer<CommandResult.Opened>,
        target: OpenTarget,
    ): ToolAnswer = succeeded(OpenPrinter.openedText(target, labelOf(answer.app)), OpenPrinter.openedJson(target))
}

private fun targetOf(request: OpenRequest): OpenTarget? {
    val route = request.route ?: return request.link?.let(OpenTarget::Link)
    return OpenTarget.Route(route, request.parameters)
}
