@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.AgentClient
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class WaitHoldsTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `waits until the check box is checked`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val remember = TapTarget.ByTag(REMEMBER_TAG, index = null)
        val isChecked = ElementCheck.HasState(NodeState.CHECKED, isExpected = true)

        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, REMEMBER_TEXT)
                AgentClient(app.portFile).use { waitingClient ->
                    val pending = waitOnAnotherThread(waitingClient, WaitCondition.Holds(remember, isChecked))
                    app.client.send(Command.Tap(remember, window = null))
                    pending.get(WAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                }
            }

        val found = waitedOf(result) as? WaitOutcome.Found
        assertEquals(REMEMBER_TAG, found?.node?.testTag, "Result: $result")
    }

    private fun waitOnAnotherThread(
        client: AgentClient,
        condition: WaitCondition,
    ): CompletableFuture<ClientResult> = CompletableFuture.supplyAsync { client.send(waitFor(condition)) }
}
