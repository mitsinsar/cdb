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

private const val COUNT_BEFORE_TAP = "Count: 0"
private const val COUNT_AFTER_TAP = "Count: 1"
private const val INCREMENT_BUTTON_NAME = "Increment"
private const val HOLD_MS = 1_000L
private const val TOO_SHORT_HOLD_MS = 100L
private const val DISCONNECTED_HOLD_MS = 5_000L
private const val TOO_SHORT_HOLD_MESSAGE = "Hold for 100 ms is outside 600..30000 ms"

class LongPressTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `counts one long press when an element is held`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCount =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, LONG_PRESSES_ZERO)
                assertLongPressed(app.client.send(longPressTarget(HOLD_MS)))
                hasNodeNamedWithin(app, LONG_PRESSES_ONE, COUNTER_TIMEOUT_MS)
            }

        assertTrue(hasCount, "No \"$LONG_PRESSES_ONE\" within $COUNTER_TIMEOUT_MS ms of long-pressing")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a hold shorter than the long-press minimum`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, LONG_PRESSES_ZERO)
                app.client.send(longPressTarget(TOO_SHORT_HOLD_MS))
            }

        assertEquals(AgentError.BadRequest(TOO_SHORT_HOLD_MESSAGE), errorOf(result), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves no button held when the client disconnects during a long press`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCounted =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COUNT_BEFORE_TAP)
                sendThenDisconnect(app, longPressTarget(DISCONNECTED_HOLD_MS))
                app.client.send(tapText(INCREMENT_BUTTON_NAME))
                hasNodeNamedWithin(app, COUNT_AFTER_TAP, COUNTER_TIMEOUT_MS)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" from a tap after a long press whose client disconnected")
    }

    private fun longPressTarget(holdMs: Long): Command.LongPress =
        Command.LongPress(TapTarget.ByTag(LONG_TARGET_TAG, index = null), window = null, holdMs = holdMs)

    private fun assertLongPressed(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isLongPressed = (outcome as? Response.Outcome.Success)?.result is CommandResult.LongPressed
        assertTrue(isLongPressed, "Long-press answered $result")
    }
}
