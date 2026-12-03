package com.mitsinsar.cdb.agent.server

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.ResponseCodec
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

internal const val WORKER_POOL_SIZE = 4
internal const val PENDING_CONNECTION_LIMIT = 16
internal const val WORKER_IDLE_TIMEOUT_MS = 30_000L
private const val ANY_FREE_PORT = 0
private const val ACCEPT_BACKLOG = 50
private const val ACCEPT_THREAD_NAME = "cdb-agent-accept"
private const val WORKER_THREAD_NAME = "cdb-agent-worker"
private val busyAnswer =
    (ResponseCodec.encode(Response(UNKNOWN_REQUEST_ID, Outcome.Failure(AgentError.Busy))) + "\n")
        .toByteArray(StandardCharsets.UTF_8)

internal class AgentServer private constructor(
    private val serverSocket: ServerSocket,
    private val connectionHandler: ConnectionHandler,
    workerIdleTimeoutMs: Long,
) : AutoCloseable {
    private val workers =
        ThreadPoolExecutor(
            WORKER_POOL_SIZE,
            WORKER_POOL_SIZE,
            workerIdleTimeoutMs,
            TimeUnit.MILLISECONDS,
            ArrayBlockingQueue(PENDING_CONNECTION_LIMIT),
            { task -> daemonThread(WORKER_THREAD_NAME, task) },
            { rejected, _ -> (rejected as? ServeConnection)?.socket?.let(::refuseAsBusy) },
        ).apply { allowCoreThreadTimeOut(true) }

    val port: Int get() = serverSocket.localPort

    val workerCount: Int get() = workers.poolSize

    fun startAccepting() {
        daemonThread(ACCEPT_THREAD_NAME, ::acceptConnections).start()
    }

    override fun close() {
        serverSocket.close()
        workers.shutdownNow().filterIsInstance<ServeConnection>().forEach { pending -> pending.socket.close() }
    }

    private fun acceptConnections() {
        runCatching { acceptForever() }.onFailure(::reportStoppedUnlessClosed)
    }

    private fun acceptForever() {
        while (true) {
            workers.execute(ServeConnection(serverSocket.accept()))
        }
    }

    private fun reportStoppedUnlessClosed(error: Throwable) {
        if (serverSocket.isClosed) return
        System.err.println("cdb: agent stopped serving: $error")
        close()
    }

    private inner class ServeConnection(
        val socket: Socket,
    ) : Runnable {
        override fun run() = connectionHandler.serve(socket)
    }

    companion object {
        fun bind(
            connectionHandler: ConnectionHandler,
            workerIdleTimeoutMs: Long = WORKER_IDLE_TIMEOUT_MS,
        ): AgentServer {
            val serverSocket = ServerSocket(ANY_FREE_PORT, ACCEPT_BACKLOG, InetAddress.getLoopbackAddress())
            return AgentServer(serverSocket, connectionHandler, workerIdleTimeoutMs)
        }
    }
}

// Runs on the accept thread, so it never waits: the answer fits in an empty send buffer, and it skips only the
// request bytes already received, so closing sends a plain end of stream instead of a reset that could drop the answer.
private fun refuseAsBusy(socket: Socket) {
    try {
        socket.use(::answerBusy)
    } catch (ignoredClientGone: IOException) {
        return
    }
}

private fun answerBusy(socket: Socket) {
    socket.getOutputStream().write(busyAnswer)
    val input = socket.getInputStream()
    input.skip(input.available().toLong())
}

private fun daemonThread(
    name: String,
    task: Runnable,
): Thread = Thread(task, name).apply { isDaemon = true }
