package dev.cdb.agent.server

import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

internal const val WORKER_POOL_SIZE = 4
private const val ANY_FREE_PORT = 0
private const val ACCEPT_BACKLOG = 50
private const val ACCEPT_THREAD_NAME = "cdb-agent-accept"
private const val WORKER_THREAD_NAME = "cdb-agent-worker"

internal class AgentServer private constructor(
    private val serverSocket: ServerSocket,
    private val connectionHandler: ConnectionHandler,
) : AutoCloseable {
    private val workers: ExecutorService =
        Executors.newFixedThreadPool(WORKER_POOL_SIZE) { task -> daemonThread(WORKER_THREAD_NAME, task) }

    val port: Int get() = serverSocket.localPort

    fun startAccepting() {
        daemonThread(ACCEPT_THREAD_NAME, ::acceptConnections).start()
    }

    override fun close() {
        serverSocket.close()
        workers.shutdownNow()
    }

    private fun acceptConnections() {
        runCatching { acceptForever() }.onFailure(::reportStoppedUnlessClosed)
    }

    private fun acceptForever() {
        while (true) {
            val socket = serverSocket.accept()
            workers.execute { connectionHandler.serve(socket) }
        }
    }

    private fun reportStoppedUnlessClosed(error: Throwable) {
        if (serverSocket.isClosed) return
        System.err.println("cdb: agent stopped serving: $error")
        close()
    }

    companion object {
        fun bind(connectionHandler: ConnectionHandler): AgentServer {
            val serverSocket = ServerSocket(ANY_FREE_PORT, ACCEPT_BACKLOG, InetAddress.getLoopbackAddress())
            return AgentServer(serverSocket, connectionHandler)
        }
    }
}

private fun daemonThread(
    name: String,
    task: Runnable,
): Thread = Thread(task, name).apply { isDaemon = true }
