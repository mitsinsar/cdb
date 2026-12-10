package com.mitsinsar.cdb.client.connection

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketException

private const val LOOPBACK_ADDRESS = "127.0.0.1"

// A socket timeout of 0 means waiting forever, so the shortest one is 1 ms.
private const val SHORTEST_SOCKET_TIMEOUT_MS = 1L
private const val NO_LINGER_SECONDS = 0
private const val CONNECTION_RESET_MESSAGE = "Connection reset"

internal class AgentConnection private constructor(
    private val socket: Socket,
) : LineExchange {
    private val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
    private val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

    override fun exchange(
        requestLine: String,
        readTimeoutMs: Long,
    ): String? {
        writer.write(requestLine)
        writer.newLine()
        writer.flush()
        socket.soTimeout = socketTimeoutOf(readTimeoutMs)
        return readAnswerLine()
    }

    // An app that exits with the connection open makes Windows reset it where other systems close it, and the JDK tells
    // a reset apart only by its message. Either way the agent is gone.
    private fun readAnswerLine(): String? =
        try {
            reader.readLine()
        } catch (error: SocketException) {
            if (error.message?.startsWith(CONNECTION_RESET_MESSAGE) != true) throw error
            null
        }

    override fun close() {
        socket.close()
    }

    companion object {
        fun open(port: Int): AgentConnection {
            val socket = Socket()
            try {
                socket.connect(InetSocketAddress(LOOPBACK_ADDRESS, port), CONNECT_TIMEOUT_MS.toInt())
                // The side that closes first keeps its port in TIME_WAIT, and a client opens a connection per command,
                // so a long script ran out of local ports. It closes once the answer is read, so a reset loses nothing.
                socket.setSoLinger(true, NO_LINGER_SECONDS)
                return AgentConnection(socket)
            } catch (error: IOException) {
                socket.close()
                throw error
            }
        }
    }
}

private fun socketTimeoutOf(readTimeoutMs: Long): Int =
    readTimeoutMs.coerceIn(SHORTEST_SOCKET_TIMEOUT_MS, Int.MAX_VALUE.toLong()).toInt()
