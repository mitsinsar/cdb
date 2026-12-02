package dev.cdb.cli

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.RequestCodec
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.response.ResponseCodec
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

private const val ANY_FREE_PORT = 0
private const val CONNECTION_BACKLOG = 8

internal class FakeAgent(
    private val answer: (Command) -> CommandResult,
) : AutoCloseable {
    private val server = ServerSocket(ANY_FREE_PORT, CONNECTION_BACKLOG, InetAddress.getLoopbackAddress())
    private val acceptor = thread(isDaemon = true, name = "fake-agent") { acceptUntilClosed() }

    val port: Int = server.localPort

    override fun close() {
        server.close()
        acceptor.join()
    }

    private fun acceptUntilClosed() {
        while (!server.isClosed) {
            val connection = acceptOrNull() ?: return
            connection.use(::answerUntilClientLeaves)
        }
    }

    private fun answerUntilClientLeaves(connection: Socket) {
        try {
            answerEachLine(connection)
        } catch (_: IOException) {
            return
        }
    }

    private fun acceptOrNull(): Socket? =
        try {
            server.accept()
        } catch (_: IOException) {
            null
        }

    private fun answerEachLine(connection: Socket) {
        val reader = connection.getInputStream().bufferedReader()
        val writer = connection.getOutputStream().bufferedWriter()
        reader.lineSequence().forEach { line ->
            writer.write(responseTo(line))
            writer.newLine()
            writer.flush()
        }
    }

    private fun responseTo(line: String): String {
        val decoded = RequestCodec.decode(line)
        check(decoded is DecodeResult.Decoded) { "The fake agent got a request it cannot read: $line" }
        val request = decoded.value
        return ResponseCodec.encode(Response(request.id, Response.Outcome.Success(answer(request.command))))
    }
}
