package dev.cdb.cli

import dev.cdb.cli.text.summarize
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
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
        is AgentError.NotFound -> describeNotFound(app, command, error)
        is AgentError.Ambiguous -> MissText.severalElementsMatch(labelOf(app), error.matches.map(::summarize))
        is AgentError.Timeout -> AgentErrorText.agentTimedOut(labelOf(app), error.message)
        is AgentError.Internal -> AgentErrorText.agentFailed(labelOf(app), error.message)
    }

private fun describeUnsupportedVersion(
    app: PortFile,
    error: AgentError.UnsupportedVersion,
): String = AgentErrorText.unsupportedVersion(labelOf(app), error.supported, ProtocolVersion.CURRENT)

internal fun labelOf(app: PortFile): String = CliText.appLabel(app.name, app.pid)
