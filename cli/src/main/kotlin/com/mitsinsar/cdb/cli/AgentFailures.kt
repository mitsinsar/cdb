package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.text.matchSummary
import com.mitsinsar.cdb.cli.window.SeveralWindows
import com.mitsinsar.cdb.cli.window.WindowText
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError

internal fun unreachableApp(
    app: PortFile,
    reason: String,
): CommandFailure = CommandFailure(ExitCode.NO_APP, CliText.unreachableApp(labelOf(app), reason))

internal fun unexpectedResult(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, AgentErrorText.unexpectedResult(labelOf(app)))

internal fun agentFailure(
    refusal: AgentRefusal,
    command: Command,
    flagNames: FlagNames,
): CommandFailure = CommandFailure(exitCodeFor(refusal.error), describe(refusal, command, flagNames))

private fun describe(
    refusal: AgentRefusal,
    command: Command,
    flagNames: FlagNames,
): String {
    val app = refusal.app
    return when (val error = refusal.error) {
        AgentError.Unauthorized -> AgentErrorText.tokenRefused(labelOf(app))
        is AgentError.UnsupportedVersion -> describeUnsupportedVersion(app, error)
        is AgentError.BadRequest -> AgentErrorText.requestRejected(labelOf(app), error.message)
        is AgentError.NotFound -> describeNotFound(NotFoundRefusal(app, command, error), flagNames)
        is AgentError.Ambiguous -> describeAmbiguous(AmbiguousRefusal(app, command, error), flagNames)
        is AgentError.CheckFailed -> describeCheckFailed(labelOf(app), error)
        is AgentError.Timeout -> describeTimeout(app, command, error)
        is AgentError.Internal -> AgentErrorText.agentFailed(labelOf(app), error.message)
        AgentError.Busy -> AgentErrorText.busy(labelOf(app))
        is AgentError.HookFailed -> describeHookFailed(app, error)
    }
}

private data class AmbiguousRefusal(
    val app: PortFile,
    val command: Command,
    val error: AgentError.Ambiguous,
)

private fun describeAmbiguous(
    refusal: AmbiguousRefusal,
    flagNames: FlagNames,
): String {
    val (app, command, error) = refusal
    if (error.windows.isNotEmpty()) return describeSeveralWindows(refusal, flagNames.window)
    val matches = error.matches.map(::matchSummary)
    return MissText.severalElementsMatch(labelOf(app), indexNameFor(command, flagNames), matches)
}

private fun describeSeveralWindows(
    refusal: AmbiguousRefusal,
    windowFlag: String,
): String {
    val several = SeveralWindows(labelOf(refusal.app), windowFlag, refusal.error.windows)
    val title = (refusal.command.windowSelector() as? WindowSelector.ByTitle)?.title
    if (title == null) return WindowText.severalWindows(several)
    return WindowText.severalTitled(several, title)
}

private fun describeTimeout(
    app: PortFile,
    command: Command,
    error: AgentError.Timeout,
): String {
    if (command !is Command.ScrollUntil) return AgentErrorText.agentTimedOut(labelOf(app), error.message)
    val miss = ScrollMiss(command.target, command.container, steps = null)
    return ScrollMissText.scrollStopped(miss, labelOf(app), error)
}

private fun describeUnsupportedVersion(
    app: PortFile,
    error: AgentError.UnsupportedVersion,
): String = AgentErrorText.unsupportedVersion(labelOf(app), error.supported, ProtocolVersion.CURRENT)

internal fun labelOf(app: PortFile): String = CliText.appLabel(app.name, app.pid)
