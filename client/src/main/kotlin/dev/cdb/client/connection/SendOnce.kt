package dev.cdb.client.connection

import dev.cdb.client.InternalCdbApi
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command

@InternalCdbApi
fun sendOnce(
    app: PortFile,
    command: Command,
    readTimeoutMs: Long = REQUEST_TIMEOUT_MS,
): ClientResult =
    sendWhileBusy(readTimeoutMs, systemRetryClock) {
        AgentClient(app).use { client -> client.send(command, readTimeoutMs) }
    }
