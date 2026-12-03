@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.AgentClient
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.sendOnce
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val CLIENT_COUNT = 2
private const val REQUESTS_PER_CLIENT = 20
private const val CLIENTS_TIMEOUT_MS = 60_000L

// More than the agent's 4 workers and 16 pending connections together.
private const val CROWD_SIZE = 40
private const val DUMPS_PER_CLIENT = 5

class ConcurrentClientsTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers two clients at the same time`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { app ->
            val results = sendInfoFromClients { AgentClient(app.portFile) }

            assertEquals(CLIENT_COUNT * REQUESTS_PER_CLIENT, results.count(::isInfoResult))
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers every command when more clients connect at once than the agent holds`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        SampleAppProcess.start(sample, cdbHome).use { app ->
            val results = sendFromClients(CROWD_SIZE) { List(DUMPS_PER_CLIENT) { sendOnce(app.portFile, dump) } }

            assertEquals(emptyList<ClientResult>(), results.filterNot(::isTreeResult))
        }
    }

    private val dump = Command.Dump(window = null)

    private fun sendInfoFromClients(openClient: () -> AgentClient): List<ClientResult> =
        sendFromClients(CLIENT_COUNT) {
            openClient().use { client -> List(REQUESTS_PER_CLIENT) { client.send(Command.Info) } }
        }

    private fun sendFromClients(
        clientCount: Int,
        sendRequests: () -> List<ClientResult>,
    ): List<ClientResult> {
        val executor = Executors.newFixedThreadPool(clientCount)
        val startTogether = CyclicBarrier(clientCount)
        try {
            val pending =
                List(clientCount) {
                    executor.submit<List<ClientResult>> {
                        startTogether.await()
                        sendRequests()
                    }
                }
            return pending.flatMap { future -> future.get(CLIENTS_TIMEOUT_MS, TimeUnit.MILLISECONDS) }
        } finally {
            executor.shutdownNow()
        }
    }

    private fun isTreeResult(result: ClientResult): Boolean {
        val outcome = (result as? ClientResult.Answered)?.outcome
        return (outcome as? Response.Outcome.Success)?.result is CommandResult.TreeResult
    }

    private fun isInfoResult(result: ClientResult): Boolean {
        val outcome = (result as? ClientResult.Answered)?.outcome
        return (outcome as? Response.Outcome.Success)?.result is CommandResult.InfoResult
    }
}
