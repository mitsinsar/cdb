package dev.cdb.cli.client

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command

internal fun sendOnce(
    app: PortFile,
    command: Command,
): ClientResult = AgentClient(app).use { client -> client.send(command) }
