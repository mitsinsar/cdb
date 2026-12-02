package dev.cdb.cli.mcp

import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.accessibility.AccessibilityPrinter
import dev.cdb.cli.accessibility.AccessibilityText
import dev.cdb.cli.accessibility.ReportText
import dev.cdb.cli.accessibility.accessibilityReportOf
import dev.cdb.cli.accessibility.reportTextOf
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.AccessibilityRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

internal fun auditAccessibility(
    request: AccessibilityRequest,
    runner: CommandRunner,
): ToolAnswer {
    val outcome = runner.run(request.app, Command.Dump(windowOf(request.window)))
    return typedOutcomeOf<CommandResult.TreeResult>(outcome).toAnswer(::accessibilityAnswer)
}

private fun accessibilityAnswer(answer: AppAnswer<CommandResult.TreeResult>): ToolAnswer {
    val report = accessibilityReportOf(answer.result)
    val json = AccessibilityPrinter.json(report)
    val warnings = listOfNotNull(AccessibilityText.PARTIAL_TREE.takeUnless { report.isComplete })
    return when (val text = reportTextOf(report, CliText.appLabel(answer.app.name, answer.app.pid))) {
        is ReportText.Printed -> succeeded(text.text, json, warnings)
        is ReportText.NoWindow -> succeeded("", json, warnings + text.note)
    }
}
