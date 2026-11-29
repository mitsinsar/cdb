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
import java.net.ConnectException

const val CONNECT_TIMEOUT_MS = 2_000L
const val REQUEST_TIMEOUT_MS = 10_000L

class AgentClient internal constructor(
    private val portFile: PortFile,
    connect: () -> LineExchange,
) : AutoCloseable {
    constructor(portFile: PortFile) : this(portFile, { AgentConnection.open(portFile.port) })

    private val connection = lazy(connect)
    private var lastRequestId = 0L

    fun send(
        command: Command,
        readTimeoutMs: Long = REQUEST_TIMEOUT_MS,
    ): ClientResult =
        try {
            exchange(nextRequest(command), readTimeoutMs)
        } catch (error: ConnectException) {
            ClientResult.Refused(CliText.connectionFailed(describe(error)))
        } catch (error: IOException) {
            ClientResult.Unreachable(CliText.connectionFailed(describe(error)))
        }

    override fun close() {
        if (connection.isInitialized()) connection.value.close()
    }

    private fun nextRequest(command: Command): Request {
        lastRequestId += 1
        return Request(lastRequestId, portFile.token, ProtocolVersion.CURRENT, command)
    }

    private fun describe(error: IOException): String = error.message ?: error.javaClass.simpleName

    private fun exchange(
        request: Request,
        readTimeoutMs: Long,
    ): ClientResult {
        val line = connection.value.exchange(RequestCodec.encode(request), readTimeoutMs)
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
