package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import java.io.BufferedInputStream
import java.io.IOException
import java.io.InputStream
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

private const val BUSY_REQUEST_TIMEOUT_MS = 2_000
private const val REFUSER_POOL_SIZE = WORKER_POOL_SIZE
private const val PENDING_REFUSAL_LIMIT = 64
private const val REFUSER_THREAD_NAME = "cdb-agent-busy"
private val busyAnswer =
    (ResponseCodec.encode(Response(UNKNOWN_REQUEST_ID, Outcome.Failure(AgentError.Busy))) + "\n")
        .toByteArray(StandardCharsets.UTF_8)

internal class BusyRefuser(
    idleTimeoutMs: Long,
) : AutoCloseable {
    private val refusals =
        ThreadPoolExecutor(
            REFUSER_POOL_SIZE,
            REFUSER_POOL_SIZE,
            idleTimeoutMs,
            TimeUnit.MILLISECONDS,
            ArrayBlockingQueue(PENDING_REFUSAL_LIMIT),
            { task -> daemonThread(REFUSER_THREAD_NAME, task) },
            { rejected, _ -> (rejected as? Refusal)?.socket?.let(::answerBusyAtOnce) },
        ).apply { allowCoreThreadTimeOut(true) }

    fun refuse(socket: Socket) {
        refusals.execute(Refusal(socket))
    }

    override fun close() {
        refusals.shutdownNow().filterIsInstance<Refusal>().forEach { pending -> closeLeftClient(pending.socket) }
    }

    private class Refusal(
        val socket: Socket,
    ) : Runnable {
        override fun run() = answerBusy(socket)
    }
}

private fun answerBusy(socket: Socket) {
    try {
        socket.use(::answerBusyAfterRequest)
    } catch (ignoredClientGone: IOException) {
        return
    }
}

// Runs on the accept thread when even the refusals are full, so it never waits: the answer fits in an empty send
// buffer. The client may lose it to a reset, as described below, and then reports the agent unreachable.
private fun answerBusyAtOnce(socket: Socket) {
    try {
        socket.use { client -> client.getOutputStream().write(busyAnswer) }
    } catch (ignoredClientGone: IOException) {
        return
    }
}

// A socket closed with request bytes unread, or before they arrive, is reset instead of ended, and on Windows a reset
// makes the client lose the answer. So the answer goes out only once the request line has been read.
private fun answerBusyAfterRequest(socket: Socket) {
    socket.soTimeout = BUSY_REQUEST_TIMEOUT_MS
    skipRequestLine(BufferedInputStream(socket.getInputStream()))
    socket.getOutputStream().write(busyAnswer)
}

private fun skipRequestLine(input: InputStream) {
    try {
        BoundedLineReader(input, MAX_REQUEST_BYTES).readLine()
    } catch (ignoredNoRequestInTime: SocketTimeoutException) {
        return
    }
}

private fun closeLeftClient(socket: Socket) {
    try {
        socket.close()
    } catch (ignoredClientGone: IOException) {
        return
    }
}
