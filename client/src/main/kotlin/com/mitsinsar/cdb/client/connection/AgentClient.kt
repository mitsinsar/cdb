package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.Request
import com.mitsinsar.cdb.protocol.request.RequestCodec
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import java.io.IOException
import java.net.ConnectException

@InternalCdbApi
const val CONNECT_TIMEOUT_MS = 2_000L

@InternalCdbApi
const val REQUEST_TIMEOUT_MS = 10_000L

@InternalCdbApi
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
            ClientResult.Refused(ConnectionText.connectionFailed(describe(error)))
        } catch (error: IOException) {
            ClientResult.Unreachable(ConnectionText.connectionFailed(describe(error)))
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
        if (line == null) return ClientResult.Unreachable(ConnectionText.CONNECTION_CLOSED)
        return interpret(line, request.id)
    }

    private fun interpret(
        line: String,
        expectedId: Long,
    ): ClientResult =
        when (val decoded = ResponseCodec.decode(line)) {
            is DecodeResult.Rejected -> ClientResult.Unreachable(ConnectionText.invalidResponse(decoded.reason))
            is DecodeResult.Decoded -> answerOf(decoded.value, expectedId)
        }

    private fun answerOf(
        response: Response,
        expectedId: Long,
    ): ClientResult {
        if (response.id != expectedId && !isBusy(response.outcome)) {
            return ClientResult.Unreachable(ConnectionText.unexpectedResponseId(expectedId, response.id))
        }
        return ClientResult.Answered(response.outcome)
    }
}
