package dev.cdb.cli.client

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

private const val LOOPBACK_ADDRESS = "127.0.0.1"

internal class AgentConnection private constructor(
    private val socket: Socket,
) : LineExchange {
    private val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
    private val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

    override fun exchange(requestLine: String): String? {
        writer.write(requestLine)
        writer.newLine()
        writer.flush()
        return reader.readLine()
    }

    override fun close() {
        socket.close()
    }

    companion object {
        fun open(port: Int): AgentConnection {
            val socket = Socket()
            try {
                socket.connect(InetSocketAddress(LOOPBACK_ADDRESS, port), CONNECT_TIMEOUT_MS.toInt())
                socket.soTimeout = REQUEST_TIMEOUT_MS.toInt()
                return AgentConnection(socket)
            } catch (error: IOException) {
                socket.close()
                throw error
            }
        }
    }
}
