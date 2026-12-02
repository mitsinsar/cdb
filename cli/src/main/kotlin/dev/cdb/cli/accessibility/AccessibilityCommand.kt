package dev.cdb.cli.accessibility

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CliText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.MissText
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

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
        val appLabel = CliText.appLabel(answer.app.name, answer.app.pid)
        when {
            options.json -> echo(AccessibilityPrinter.json(report).toJsonText())
            report.windows.isEmpty() -> echo(MissText.noWindowShowing(appLabel), err = true)
            else -> echo(AccessibilityPrinter.text(report, appLabel))
        }
    }
}
