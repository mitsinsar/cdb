package dev.cdb.cli

import dev.cdb.cli.text.summarize
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.NotFoundReason

internal fun unreachableApp(
    app: PortFile,
    reason: String,
): CommandFailure = CommandFailure(ExitCode.NO_APP, CliText.unreachableApp(labelOf(app), reason))

internal fun unexpectedResult(app: PortFile): CommandFailure =
    CommandFailure(ExitCode.AGENT_ERROR, AgentErrorText.unexpectedResult(labelOf(app)))

internal fun agentFailure(
    app: PortFile,
    command: Command,
    error: AgentError,
): CommandFailure = CommandFailure(exitCodeFor(error), describe(app, command, error))

private fun describe(
    app: PortFile,
    command: Command,
    error: AgentError,
): String =
    when (error) {
        AgentError.Unauthorized -> AgentErrorText.tokenRefused(labelOf(app))
        is AgentError.UnsupportedVersion -> describeUnsupportedVersion(app, error)
        is AgentError.BadRequest -> AgentErrorText.requestRejected(labelOf(app), error.message)
        is AgentError.NotFound -> describeNotFound(app, command, error)
        is AgentError.Ambiguous -> MissText.severalElementsMatch(labelOf(app), error.matches.map(::summarize))
        is AgentError.Timeout -> AgentErrorText.agentTimedOut(labelOf(app), error.message)
        is AgentError.Internal -> AgentErrorText.agentFailed(labelOf(app), error.message)
    }

private fun describeUnsupportedVersion(
    app: PortFile,
    error: AgentError.UnsupportedVersion,
): String = AgentErrorText.unsupportedVersion(labelOf(app), error.supported, ProtocolVersion.CURRENT)

private fun describeNotFound(
    app: PortFile,
    command: Command,
    error: AgentError.NotFound,
): String {
    if (error.reason == NotFoundReason.END_OF_SCROLL && command is Command.ScrollUntil) {
        val miss = ScrollMiss(command.target, command.container, error.steps)
        return MissText.endOfScroll(miss, labelOf(app), error.closest)
    }
    return describeMissing(app, command, error)
}

private fun describeMissing(
    app: PortFile,
    command: Command,
    error: AgentError.NotFound,
): String =
    when (error.subject) {
        MissingSubject.WINDOW -> describeMissingWindow(app, command.windowSelector(), error.closest)
        MissingSubject.ELEMENT -> describeMissingElement(app, command, error.closest)
    }

private fun describeMissingElement(
    app: PortFile,
    command: Command,
    closest: List<String>,
): String {
    if (command is Command.Drag) return MissText.noElementAtDragEnds(command, labelOf(app), closest)
    return when (val target = command.elementTarget()) {
        is TapTarget.ByText -> MissText.noElementWithText(target, labelOf(app), closest)
        is TapTarget.ByTag -> MissText.noElementTagged(target.tag, labelOf(app), closest)
        is TapTarget.At, null -> MissText.noElementMatches(labelOf(app), closest)
    }
}

private fun describeMissingWindow(
    app: PortFile,
    window: WindowSelector?,
    closest: List<String>,
): String =
    when (window) {
        is WindowSelector.ByTitle -> MissText.noWindowTitled(window.title, labelOf(app), closest)
        is WindowSelector.ByIndex -> MissText.noWindowAtIndex(window.index, labelOf(app), closest)
        null -> MissText.noWindowShowing(labelOf(app))
    }

private fun labelOf(app: PortFile): String = CliText.appLabel(app.name, app.pid)
