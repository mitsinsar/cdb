package dev.cdb.inspector.server

import java.net.InetAddress
import java.net.Socket

private const val READ_TIMEOUT_MS = 10_000

fun rawGet(
    port: Int,
    path: String,
    host: String,
): String =
    Socket(InetAddress.getLoopbackAddress(), port).use { socket ->
        socket.soTimeout = READ_TIMEOUT_MS
        val request = "GET $path HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n"
        socket.getOutputStream().write(request.toByteArray(Charsets.US_ASCII))
        socket.getInputStream().readBytes().toString(Charsets.UTF_8)
    }

fun statusOf(rawAnswer: String): Int = rawAnswer.substringAfter(' ').substringBefore(' ').toInt()
