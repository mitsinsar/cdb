package dev.cdb.cli.launch

import dev.cdb.cli.CliText
import dev.cdb.cli.DurationText
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.toJsonText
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

    fun json(app: LaunchedApp): String =
        jsonObjectOf(
            "name" to JsonString(app.portFile.name),
            "pid" to jsonNumber(app.portFile.pid),
            "launchId" to JsonString(app.launchId),
            "logFile" to logFileJson(app.logFile),
            "agentVersion" to JsonString(app.portFile.agentVersion),
        ).toJsonText()

    fun otherApps(others: List<PortFile>): String =
        LaunchOutcomeText.otherLaunchedApps(others.map { other -> CliText.appLabel(other.name, other.pid) })

    fun failedEarly(
        failed: ReadinessState.FailedEarly,
        context: FailureContext,
    ): String = withLogTail(earlyExitSummary(failed, context), context)

    fun timedOut(
        timedOut: ReadinessState.TimedOut,
        context: FailureContext,
        aftermath: String,
    ): String = withLogTail("${timeoutSummary(timedOut, context.timeoutMs)} $aftermath", context)
}

internal fun targetLabel(target: LaunchTarget): String =
    when (target) {
        is LaunchTarget.Jar -> target.path.toString()
        is LaunchTarget.MainClass -> target.main
        is LaunchTarget.Command -> target.words.first()
    }

private fun logFileJson(logFile: Path?): JsonValue {
    if (logFile == null) return JsonNull
    return JsonString(logFile.toString())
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
