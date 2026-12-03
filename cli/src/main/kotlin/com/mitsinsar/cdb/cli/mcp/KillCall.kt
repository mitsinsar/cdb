package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.kill.AppKiller
import com.mitsinsar.cdb.cli.kill.KillFlags
import com.mitsinsar.cdb.cli.kill.KillOutcome
import com.mitsinsar.cdb.cli.kill.KillPrinter
import com.mitsinsar.cdb.cli.kill.KillQuery
import com.mitsinsar.cdb.cli.kill.KillReport
import com.mitsinsar.cdb.cli.kill.StopPlanChoice
import com.mitsinsar.cdb.cli.kill.chooseStopPlan
import com.mitsinsar.cdb.cli.kill.exitCode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.mcp.tools.cdb.KillRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal fun killApps(
    request: KillRequest,
    killer: AppKiller,
): ToolAnswer {
    val flags = KillFlags(request.app, request.all, request.timeoutMs, request.force, request.noForce)
    return when (val choice = chooseStopPlan(flags, KILL_PARAMETERS)) {
        is StopPlanChoice.Chosen -> stopApps(request, choice.plan, killer)
        is StopPlanChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun stopApps(
    request: KillRequest,
    plan: StopPlan,
    killer: AppKiller,
): ToolAnswer =
    when (val outcome = killer.kill(KillQuery(request.app, request.all), plan)) {
        is KillOutcome.Done -> killAnswerOf(outcome.report)
        is KillOutcome.Failed -> failedWith(outcome.failure)
    }

internal fun killAnswerOf(report: KillReport): ToolAnswer {
    if (report.exitCode() != ExitCode.DONE) return ToolAnswer.Failed(partialKillMessage(report))
    return succeeded(KillPrinter.text(report.stopped, report.plan), KillPrinter.json(report.stopped))
}

private fun partialKillMessage(report: KillReport): String {
    val stoppedLines = listOf(KillPrinter.text(report.stopped, report.plan)).filter(String::isNotEmpty)
    val problems = KillPrinter.problems(report.checked, report.stopped, report.plan)
    return (stoppedLines + problems).joinToString(LINE_BREAK)
}
