package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command

@InternalCdbApi
fun sendOnce(
    app: PortFile,
    command: Command,
    readTimeoutMs: Long = REQUEST_TIMEOUT_MS,
): ClientResult =
    sendWhileBusy(readTimeoutMs, systemRetryClock) {
        AgentClient(app).use { client -> client.send(command, readTimeoutMs) }
    }
