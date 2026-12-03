package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.accessibility.AccessibilityPrinter
import com.mitsinsar.cdb.cli.accessibility.AccessibilityText
import com.mitsinsar.cdb.cli.accessibility.ReportText
import com.mitsinsar.cdb.cli.accessibility.accessibilityReportOf
import com.mitsinsar.cdb.cli.accessibility.reportTextOf
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.AccessibilityRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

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
