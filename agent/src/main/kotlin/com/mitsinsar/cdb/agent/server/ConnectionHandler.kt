package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import java.io.BufferedInputStream
import java.io.BufferedWriter
import java.io.IOException
import java.io.OutputStreamWriter
import java.net.Socket
import java.nio.charset.StandardCharsets

internal const val MAX_REQUEST_BYTES = 1_048_576
internal const val IDLE_TIMEOUT_MS = 30_000

private val tooLongResponse =
    Response(
        UNKNOWN_REQUEST_ID,
        Outcome.Failure(AgentError.BadRequest("The request is longer than $MAX_REQUEST_BYTES bytes")),
    )

internal class ConnectionHandler(
    private val dispatcher: RequestDispatcher,
    private val idleTimeoutMs: Int = IDLE_TIMEOUT_MS,
) {
    fun serve(socket: Socket) {
        runCatching { socket.use(::serveLines) }.onFailure(::reportUnlessDisconnected)
    }

    private fun serveLines(socket: Socket) {
        socket.soTimeout = idleTimeoutMs
        val input = BufferedInputStream(socket.getInputStream())
        val reader = BoundedLineReader(input, MAX_REQUEST_BYTES)
        val client = SocketClientLink(socket, input, idleTimeoutMs)
        val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
        while (true) {
            val reply = replyTo(reader.readLine(), client)
            if (reply !is Reply.Answer || client.hasSeenDisconnect) return
            writer.writeResponse(reply.response)
            if (!reply.keepsConnectionOpen) return
        }
    }

    private fun replyTo(
        read: LineRead,
        client: ClientLink,
    ): Reply =
        when (read) {
            LineRead.EndOfStream -> Reply.Close
            LineRead.TooLong -> Reply.Answer(tooLongResponse, keepsConnectionOpen = false)
            is LineRead.Line -> answer(dispatcher.dispatch(read.text, client))
        }

    private fun answer(response: Response): Reply {
        val isUnauthorized = response.outcome == Outcome.Failure(AgentError.Unauthorized)
        return Reply.Answer(response, keepsConnectionOpen = !isUnauthorized)
    }

    private fun BufferedWriter.writeResponse(response: Response) {
        write(ResponseCodec.encode(response))
        newLine()
        flush()
    }

    private fun reportUnlessDisconnected(error: Throwable) {
        if (error is IOException) return
        System.err.println("cdb: connection failed: $error")
    }

    private sealed interface Reply {
        data class Answer(
            val response: Response,
            val keepsConnectionOpen: Boolean,
        ) : Reply

        data object Close : Reply
    }
}
