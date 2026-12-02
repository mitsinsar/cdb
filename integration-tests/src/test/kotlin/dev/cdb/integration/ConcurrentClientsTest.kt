@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import dev.cdb.client.InternalCdbApi
import dev.cdb.client.connection.AgentClient
import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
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
private const val CLIENTS_TIMEOUT_MS = 30_000L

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

    private fun sendInfoFromClients(openClient: () -> AgentClient): List<ClientResult> {
        val executor = Executors.newFixedThreadPool(CLIENT_COUNT)
        val startTogether = CyclicBarrier(CLIENT_COUNT)
        try {
            val pending =
                List(CLIENT_COUNT) {
                    executor.submit<List<ClientResult>> { sendInfoRequests(openClient(), startTogether) }
                }
            return pending.flatMap { future -> future.get(CLIENTS_TIMEOUT_MS, TimeUnit.MILLISECONDS) }
        } finally {
            executor.shutdownNow()
        }
    }

    private fun sendInfoRequests(
        client: AgentClient,
        startTogether: CyclicBarrier,
    ): List<ClientResult> =
        client.use {
            startTogether.await()
            List(REQUESTS_PER_CLIENT) { client.send(Command.Info) }
        }

    private fun isInfoResult(result: ClientResult): Boolean {
        val outcome = (result as? ClientResult.Answered)?.outcome
        return (outcome as? Response.Outcome.Success)?.result is CommandResult.InfoResult
    }
}
