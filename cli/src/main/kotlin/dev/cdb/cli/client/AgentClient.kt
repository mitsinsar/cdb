package dev.cdb.cli.client

import dev.cdb.cli.CliText
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.Request
import dev.cdb.protocol.request.RequestCodec
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.ResponseCodec
import java.io.IOException

const val CONNECT_TIMEOUT_MS = 2_000L
const val REQUEST_TIMEOUT_MS = 10_000L

class AgentClient(
    private val portFile: PortFile,
) : AutoCloseable {
    private val connection = lazy { AgentConnection.open(portFile.port) }
    private var lastRequestId = 0L

    fun send(command: Command): ClientResult {
        val request = Request(++lastRequestId, portFile.token, ProtocolVersion.CURRENT, command)
        return try {
            exchange(request)
        } catch (error: IOException) {
            ClientResult.Unreachable(CliText.connectionFailed(error.message ?: error.javaClass.simpleName))
        }
    }

    override fun close() {
        if (connection.isInitialized()) connection.value.close()
    }

    private fun exchange(request: Request): ClientResult {
        val line = connection.value.exchange(RequestCodec.encode(request))
        if (line == null) return ClientResult.Unreachable(CliText.CONNECTION_CLOSED)
        return interpret(line, request.id)
    }

    private fun interpret(
        line: String,
        expectedId: Long,
    ): ClientResult =
        when (val decoded = ResponseCodec.decode(line)) {
            is DecodeResult.Rejected -> ClientResult.Unreachable(CliText.invalidResponse(decoded.reason))
            is DecodeResult.Decoded -> answerOf(decoded.value, expectedId)
        }

    private fun answerOf(
        response: Response,
        expectedId: Long,
    ): ClientResult {
        if (response.id != expectedId) {
            return ClientResult.Unreachable(CliText.unexpectedResponseId(expectedId, response.id))
        }
        return ClientResult.Answered(response.outcome)
    }
}
