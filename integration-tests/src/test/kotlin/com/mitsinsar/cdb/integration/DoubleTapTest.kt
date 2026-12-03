@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val DOUBLE_CLICKS_ONE = "Double-clicks: 1"
private const val DOUBLE_CLICK_TIMEOUT_MS = 10_000L
private const val FAR_OUTSIDE = 5000.0

class DoubleTapTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `counts one double click when an element is double-tapped`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCount =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DOUBLE_CLICKS_ZERO)
                assertDoubleTapped(
                    app.client.send(Command.DoubleTap(TapTarget.ByTag(DOUBLE_TARGET_TAG, index = null), window = null)),
                )
                awaitCondition(DOUBLE_CLICK_TIMEOUT_MS) {
                    dumpNodes(app).any { node ->
                        node.name == DOUBLE_CLICKS_ONE
                    }
                }
            }

        assertTrue(hasCount, "No \"$DOUBLE_CLICKS_ONE\" within $DOUBLE_CLICK_TIMEOUT_MS ms of double-tapping")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a double-tap outside the window without sending events`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, countAfter) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DOUBLE_CLICKS_ZERO)
                val answer = app.client.send(Command.DoubleTap(TapTarget.At(FAR_OUTSIDE, FAR_OUTSIDE), window = null))
                answer to dumpNodes(app).firstOrNull { node -> node.name?.startsWith("Double-clicks") == true }?.name
            }

        val error = ((result as? ClientResult.Answered)?.outcome as? Response.Outcome.Failure)?.error
        assertTrue(error is AgentError.BadRequest, "Expected BadRequest, got $result")
        assertEquals(DOUBLE_CLICKS_ZERO, countAfter)
    }

    private fun assertDoubleTapped(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isDoubleTapped = (outcome as? Response.Outcome.Success)?.result is CommandResult.DoubleTapped
        assertTrue(isDoubleTapped, "Double-tap answered $result")
    }
}
