package dev.cdb.client

import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

internal inline fun <reified T : CommandResult> CdbApp.sendExpecting(command: Command): T =
    expectedResultOf(command, answerTo(command))

internal inline fun <reified T : CommandResult> CdbApp.expectedResultOf(
    command: Command,
    answer: ClientResult,
): T {
    val result = commandResultOf(portFile, command, answer)
    return result as? T ?: throw unexpectedResult(portFile, command, result)
}
