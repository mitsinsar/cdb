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
        is AgentError.NotFound -> describeNotFound(app, command, error)
        is AgentError.Ambiguous -> describeAmbiguous(app, indexNameFor(command, flagNames), error)
        is AgentError.CheckFailed -> AgentErrorText.agentFailed(labelOf(app), "The ${error.node.role} failed the check")
        is AgentError.Timeout -> describeTimeout(app, command, error)
        is AgentError.Internal -> AgentErrorText.agentFailed(labelOf(app), error.message)
    }
}

private fun describeAmbiguous(
    app: PortFile,
    indexName: String,
    error: AgentError.Ambiguous,
): String = MissText.severalElementsMatch(labelOf(app), indexName, error.matches.map(::summarize))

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
