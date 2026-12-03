package com.mitsinsar.cdb.cli.accessibility

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class AccessibilityCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "accessibility") {
    private val window by windowOption(AccessibilityText.WINDOW_OPTION_HELP)

    override fun help(context: Context): String = AccessibilityText.HELP

    override fun helpEpilog(context: Context): String = AccessibilityText.EXAMPLE

    override fun run() {
        val answer = answerOrExit<CommandResult.TreeResult>(runner.run(options.app, Command.Dump(window)))
        val report = accessibilityReportOf(answer.result)
        if (!report.isComplete) echo(AccessibilityText.PARTIAL_TREE, err = true)
        printReport(answer, report)
        if (report.unlabelledControlCount() > 0) throw ProgramResult(ExitCode.CHECK_FAILED.value)
    }

    private fun printReport(
        answer: AppAnswer<CommandResult.TreeResult>,
        report: AccessibilityReport,
    ) {
        if (options.json) {
            echo(AccessibilityPrinter.json(report).toJsonText())
            return
        }
        when (val text = reportTextOf(report, CliText.appLabel(answer.app.name, answer.app.pid))) {
            is ReportText.Printed -> echo(text.text)
            is ReportText.NoWindow -> echo(text.note, err = true)
        }
    }
}
