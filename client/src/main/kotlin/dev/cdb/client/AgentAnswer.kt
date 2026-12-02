package dev.cdb.client

import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.wireName
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.describe

internal fun commandResultOf(
    app: PortFile,
    command: Command,
    answer: ClientResult,
): CommandResult =
    when (answer) {
        is ClientResult.Answered -> resultOf(app, command, answer.outcome)
        is ClientResult.Refused -> throw unreachable(app, answer.reason)
        is ClientResult.Unreachable -> throw unreachable(app, answer.reason)
    }

internal fun unexpectedResult(
    app: PortFile,
    command: Command,
    result: CommandResult,
): CdbException.UnexpectedResult =
    CdbException.UnexpectedResult(result, ClientText.unexpectedResult(labelOf(app), command.wireName, result))

internal fun labelOf(app: PortFile): String = ClientText.appLabel(app.name, app.pid)

private fun resultOf(
    app: PortFile,
    command: Command,
    outcome: Response.Outcome,
): CommandResult =
    when (outcome) {
        is Response.Outcome.Success -> outcome.result
        is Response.Outcome.Failure -> throw refused(app, command, outcome)
    }

private fun refused(
    app: PortFile,
    command: Command,
    failure: Response.Outcome.Failure,
): CdbException.Refused =
    CdbException.Refused(failure.error, ClientText.refused(labelOf(app), command.wireName, failure.error.describe()))

private fun unreachable(
    app: PortFile,
    reason: String,
): CdbException.Unreachable = CdbException.Unreachable(ClientText.unreachable(labelOf(app), reason))
