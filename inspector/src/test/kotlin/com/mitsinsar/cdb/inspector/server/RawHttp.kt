package com.mitsinsar.cdb.inspector.server

import java.net.InetAddress
import java.net.Socket

private const val READ_TIMEOUT_MS = 10_000

fun rawGet(
    port: Int,
    path: String,
    host: String,
): String = rawRequest(RawRequest("GET", port, path, host))

data class RawRequest(
    val method: String,
    val port: Int,
    val path: String,
    val host: String,
    val token: String? = null,
)

fun rawRequest(request: RawRequest): String =
    Socket(InetAddress.getLoopbackAddress(), request.port).use { socket ->
        socket.soTimeout = READ_TIMEOUT_MS
        val tokenLine = request.token?.let { token -> "$TOKEN_HEADER: $token\r\n" }.orEmpty()
        val requestLine = "${request.method} ${request.path} HTTP/1.1\r\n"
        val text = "${requestLine}Host: ${request.host}\r\n${tokenLine}Connection: close\r\n\r\n"
        socket.getOutputStream().write(text.toByteArray(Charsets.US_ASCII))
        socket.getInputStream().readBytes().toString(Charsets.UTF_8)
    }

fun statusOf(rawAnswer: String): Int = rawAnswer.substringAfter(' ').substringBefore(' ').toInt()

fun bodyOf(rawAnswer: String): String = rawAnswer.substringAfter("\r\n\r\n")
