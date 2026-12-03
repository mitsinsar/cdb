package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal inline fun <reified T : CommandResult> CdbApp.sendExpecting(command: Command): T =
    expectedResultOf(command, answerTo(command))

internal inline fun <reified T : CommandResult> CdbApp.expectedResultOf(
    command: Command,
    answer: ClientResult,
): T {
    val result = commandResultOf(portFile, command, answer)
    return result as? T ?: throw unexpectedResult(portFile, command, result)
}
