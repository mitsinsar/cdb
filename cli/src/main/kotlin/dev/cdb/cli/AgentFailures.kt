package dev.cdb.cli

import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.response.AgentError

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
        is AgentError.NotFound -> describeNotFound(app, command, error.closest)
        is AgentError.Ambiguous -> MissText.severalElementsMatch(app.name, error.matches.size)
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
    closest: List<String>,
): String =
    when (command) {
        is Command.Dump -> describeMissingWindow(app, command.window, closest)
        is Command.Screenshot -> describeMissingWindow(app, command.window, closest)
        is Command.Tap, Command.Info -> MissText.noElementMatches(app.name, closest)
    }

private fun describeMissingWindow(
    app: PortFile,
    window: WindowSelector?,
    closest: List<String>,
): String =
    when (window) {
        is WindowSelector.ByTitle -> MissText.noWindowTitled(window.title, app.name, closest)
        is WindowSelector.ByIndex -> MissText.noWindowAtIndex(window.index, app.name, closest)
        null -> MissText.noWindowShowing(app.name)
    }

private fun labelOf(app: PortFile): String = CliText.appLabel(app.name, app.pid)
