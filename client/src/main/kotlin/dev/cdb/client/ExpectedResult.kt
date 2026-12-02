package dev.cdb.client

import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

internal inline fun <reified T : CommandResult> CdbApp.sendExpecting(command: Command): T {
    val result = send(command)
    return result as? T ?: throw unexpectedResult(portFile, command, result)
}
