package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.readTimeoutOf
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.time.Duration

/**
 * An app with the cdb agent, found by [Cdb.connect]. Each command opens its own connection, so it holds none. Its
 * typed commands (`tap`, `type`, `waitFor`, `screenshot`, `readState`, `open` and the others) are extension
 * functions, which Java calls as static methods of `CdbAppActions`, `CdbAppReading` and `CdbAppWaits`.
 *
 * Every command throws [CdbException.Unreachable] when the agent cannot be reached or does not answer in time,
 * [CdbException.Refused] when the agent refuses it (with the agent's
 * [com.mitsinsar.cdb.protocol.response.AgentError]), and [CdbException.UnexpectedResult] when the agent answers with
 * another kind of result.
 */
class CdbApp internal constructor(
    internal val portFile: PortFile,
    val agentVersion: String,
    private val sendToAgent: (PortFile, Command, Long) -> ClientResult,
) {
    val name: String = portFile.name
    val pid: Long = portFile.pid

    /** Sends [command] as it is and returns the agent's result. An agent too old for the command refuses it. */
    fun send(command: Command): CommandResult = commandResultOf(portFile, command, answerTo(command))

    internal fun answerTo(command: Command): ClientResult = sendToAgent(portFile, command, readTimeoutOf(command))

    companion object {
        @JvmField
        val DEFAULT_WAIT_TIMEOUT: Duration = Duration.ofMillis(DEFAULT_WAIT_TIMEOUT_MS)
    }
}
