package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.output.jsonTextOrNull
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import java.nio.file.Path

private const val INSTRUMENT_MODULE = "java.instrument"
private const val MODULE_NOT_FOUND = "not found"

internal data class LaunchedApp(
    val portFile: PortFile,
    val launchId: String,
    val logFile: Path?,
)

internal data class FailureContext(
    val timeoutMs: Long,
    val targetLabel: String,
    val logFile: Path?,
    val logTail: List<String>,
)

internal object LaunchPrinter {
    fun text(app: LaunchedApp): String =
        LaunchOutcomeText.launched(CliText.appLabel(app.portFile.name, app.portFile.pid), app.logFile?.toString())

    fun json(app: LaunchedApp): JsonObject =
        jsonObjectOf(
            "name" to JsonString(app.portFile.name),
            "pid" to jsonNumber(app.portFile.pid),
            "launchId" to JsonString(app.launchId),
            "logFile" to jsonTextOrNull(app.logFile?.toString()),
            "agentVersion" to JsonString(app.portFile.agentVersion),
        )

    fun otherApps(ready: LaunchResult.Ready): String? {
        if (ready.others.isEmpty()) return null
        val usedLabel = appLabelOf(ready.app.portFile)
        val otherLabels = ready.others.map(::appLabelOf)
        if (!isBareGradleTask(ready.running.target)) return LaunchOutcomeText.otherLaunchedApps(otherLabels)
        return LaunchOutcomeText.severalGradleApps(usedLabel, otherLabels)
    }

    fun failedEarly(
        failed: ReadinessState.FailedEarly,
        context: FailureContext,
        cleanup: Cleanup,
    ): String = withLogTail(withCleanup(earlyExitSummary(failed, context), cleanup), context)

    fun timedOut(
        timedOut: ReadinessState.TimedOut,
        context: FailureContext,
        cleanup: Cleanup,
    ): String = withLogTail(withCleanup(timeoutSummary(timedOut, context.timeoutMs), cleanup), context)

    fun failedToLoad(
        problem: String,
        context: FailureContext,
        cleanup: Cleanup,
    ): String = withLogTail(withCleanup(problem, cleanup), context)

    fun withCleanup(
        summary: String,
        cleanup: Cleanup,
    ): String {
        val cleanupText = cleanupTextOf(cleanup) ?: return summary
        return "$summary $cleanupText"
    }
}

internal fun targetLabel(target: LaunchTarget): String =
    when (target) {
        is LaunchTarget.Jar -> target.path.toString()
        is LaunchTarget.MainClass -> target.main
        is LaunchTarget.Command -> target.words.first()
        is LaunchTarget.Gradle -> target.wrapper.toString()
        is LaunchTarget.Bundle -> target.bundle.root.toString()
    }

private fun appLabelOf(portFile: PortFile): String = CliText.appLabel(portFile.name, portFile.pid)

private fun isBareGradleTask(target: LaunchTarget): Boolean =
    target is LaunchTarget.Gradle && target.task.projectPath == null

private fun cleanupTextOf(cleanup: Cleanup): String? =
    when (cleanup) {
        Cleanup.NOTHING_LEFT -> null
        Cleanup.STOPPED -> LaunchOutcomeText.STOPPED
        Cleanup.STILL_RUNNING -> LaunchOutcomeText.STILL_RUNNING
        Cleanup.KEPT -> LaunchOutcomeText.KEPT_RUNNING
    }

private fun earlyExitSummary(
    failed: ReadinessState.FailedEarly,
    context: FailureContext,
): String {
    if (context.logTail.any(::isMissingInstrument)) return LaunchText.packagedApp(context.targetLabel)
    return LaunchOutcomeText.exitedEarly(failed.exitCode)
}

private fun isMissingInstrument(line: String): Boolean = INSTRUMENT_MODULE in line && MODULE_NOT_FOUND in line

private fun timeoutSummary(
    timedOut: ReadinessState.TimedOut,
    timeoutMs: Long,
): String {
    val timeoutText = DurationText.of(timeoutMs)
    val isHandOffWithoutApp = timedOut.hasExitedCleanly && timedOut.stageReached == LaunchStage.PROCESS_STARTED
    if (isHandOffWithoutApp) return LaunchOutcomeText.exitedCleanlyWithoutApp(timeoutText)
    return LaunchOutcomeText.notReadyInTime(timeoutText, timedOut.stageReached)
}

private fun withLogTail(
    summary: String,
    context: FailureContext,
): String {
    val logFile = context.logFile ?: return summary
    if (context.logTail.isEmpty()) return summary
    return "$summary\n${LaunchOutcomeText.logTail(logFile.toString(), context.logTail)}"
}
