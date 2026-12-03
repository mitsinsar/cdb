package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.Request
import com.mitsinsar.cdb.protocol.request.RequestCodec
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.Socket
import java.nio.charset.StandardCharsets

private const val READ_TIMEOUT_MS = 10_000

class AgentConnection(
    private val portFile: PortFile,
) : AutoCloseable {
    private val socket = Socket(InetAddress.getLoopbackAddress(), portFile.port).apply { soTimeout = READ_TIMEOUT_MS }
    private val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))

    fun sendInfo(id: Long): Response = send(id, Command.Info)

    fun send(
        id: Long,
        command: Command,
    ): Response {
        sendBytes(RequestCodec.encode(Request(id, portFile.token, ProtocolVersion.CURRENT, command)) + "\n")
        return readResponse()
    }

    fun sendBytes(text: String) {
        socket.getOutputStream().write(text.toByteArray(StandardCharsets.UTF_8))
        socket.getOutputStream().flush()
    }

    fun readResponse(): Response {
        val line = reader.readLine()
        checkNotNull(line) { "The agent closed the connection" }
        val decoded = ResponseCodec.decode(line)
        check(decoded is DecodeResult.Decoded) { "Unreadable response: $line" }
        return decoded.value
    }

    fun isClosedByAgent(): Boolean = reader.readLine() == null

    override fun close() = socket.close()
}
