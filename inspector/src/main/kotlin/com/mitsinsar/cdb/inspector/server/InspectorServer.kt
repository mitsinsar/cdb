package com.mitsinsar.cdb.inspector.server

import com.mitsinsar.cdb.inspector.InspectorSetup
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

internal const val WORKER_THREAD_NAME = "cdb-inspector"
private const val ANY_FREE_PORT = 0
private const val DEFAULT_BACKLOG = 0
private const val STOP_AT_ONCE = 0
private const val NO_BODY = -1L
private const val HOST_HEADER = "Host"
private const val HEAD_METHOD = "HEAD"

internal class InspectorServer(
    setup: InspectorSetup,
    private val token: PageToken,
    page: PageFiles,
) {
    private val routes = ApiRoutes(setup, page)
    private val httpServer = HttpServer.create()
    private val worker: ExecutorService = Executors.newSingleThreadExecutor(::workerThread)

    fun start(): Int {
        bindToLoopback()
        httpServer.createContext(PAGE_ROUTE, ::handle)
        httpServer.executor = worker
        httpServer.start()
        return httpServer.address.port
    }

    fun stop() {
        httpServer.stop(STOP_AT_ONCE)
        worker.shutdownNow()
    }

    fun boundAddress(): InetAddress = httpServer.address.address

    fun addressAt(port: Int): String = "http://$LOOPBACK_HOST:$port/#token=${token.text}"

    private fun bindToLoopback() {
        try {
            httpServer.bind(InetSocketAddress(LOOPBACK_HOST, ANY_FREE_PORT), DEFAULT_BACKLOG)
        } catch (error: IOException) {
            releaseAfterFailedBind(error)
            throw error
        }
    }

    private fun releaseAfterFailedBind(error: IOException) {
        worker.shutdownNow()
        runCatching { httpServer.stop(STOP_AT_ONCE) }.exceptionOrNull()?.let(error::addSuppressed)
    }

    private fun handle(exchange: HttpExchange) {
        try {
            send(exchange, answerFor(exchange))
        } finally {
            exchange.close()
        }
    }

    private fun answerFor(exchange: HttpExchange): Answer {
        val request =
            GuardedRequest(
                method = exchange.requestMethod,
                path = exchange.requestURI.path,
                host = exchange.requestHeaders.getFirst(HOST_HEADER),
                token = exchange.requestHeaders.getFirst(TOKEN_HEADER),
            )
        return when (val verdict = guard(request, httpServer.address.port, token)) {
            is GuardVerdict.Refused -> errorAnswer(verdict.status, verdict.message)
            GuardVerdict.Allowed -> routedAnswer(request.path, exchange.requestURI.rawQuery)
        }
    }

    private fun routedAnswer(
        path: String,
        rawQuery: String?,
    ): Answer =
        runCatching { routes.answer(path, rawQuery) }
            .getOrElse { error ->
                errorAnswer(HttpURLConnection.HTTP_INTERNAL_ERROR, ServerText.internalFailure(error))
            }
}

private fun send(
    exchange: HttpExchange,
    answer: Answer,
) {
    val body = answer.body.toByteArray(Charsets.UTF_8)
    val headers = SECURITY_HEADERS + (CONTENT_TYPE_HEADER to answer.contentType) + answer.headers
    headers.forEach { (name, value) -> exchange.responseHeaders.set(name, value) }
    val isBodySent = body.isNotEmpty() && exchange.requestMethod != HEAD_METHOD
    val contentLength = if (isBodySent) body.size.toLong() else NO_BODY
    exchange.sendResponseHeaders(answer.status, contentLength)
    if (isBodySent) exchange.responseBody.write(body)
}

private fun workerThread(task: Runnable): Thread = Thread(task, WORKER_THREAD_NAME).apply { isDaemon = true }
