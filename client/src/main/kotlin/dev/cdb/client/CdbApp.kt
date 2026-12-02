package dev.cdb.client

import dev.cdb.client.connection.ClientResult
import dev.cdb.client.connection.readTimeoutOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult

/** An app with the cdb agent, found by [Cdb.connect]. Each command opens its own connection, so it holds none. */
class CdbApp internal constructor(
    private val portFile: PortFile,
    val agentVersion: String,
    private val sendToAgent: (PortFile, Command, Long) -> ClientResult,
) {
    val name: String = portFile.name
    val pid: Long = portFile.pid

    /**
     * Sends [command] as it is and returns the agent's result. An agent too old for the command refuses it.
     * @throws CdbException.Refused when the agent refuses the command, with its [dev.cdb.protocol.response.AgentError].
     * @throws CdbException.Unreachable when the agent cannot be reached or does not answer in time.
     */
    fun send(command: Command): CommandResult =
        commandResultOf(portFile, command, sendToAgent(portFile, command, readTimeoutOf(command)))
}
