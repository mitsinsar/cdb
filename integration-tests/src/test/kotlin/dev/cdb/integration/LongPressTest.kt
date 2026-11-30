package dev.cdb.integration

import dev.cdb.cli.client.ClientResult
import dev.cdb.protocol.ProtocolVersion
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.Request
import dev.cdb.protocol.request.RequestCodec
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.net.InetAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.nio.file.Path

private const val LONG_PRESSES_ONE = "Long presses: 1"
private const val COUNT_BEFORE_TAP = "Count: 0"
private const val COUNT_AFTER_TAP = "Count: 1"
private const val INCREMENT_BUTTON_NAME = "Increment"
private const val HOLD_MS = 1_000L
private const val TOO_SHORT_HOLD_MS = 100L
private const val DISCONNECTED_HOLD_MS = 5_000L
private const val DISCONNECT_AFTER_MS = 200L
private const val RELEASE_SETTLE_MS = 500L
private const val COUNTER_TIMEOUT_MS = 10_000L
private const val REQUEST_ID = 1L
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
                awaitNodeNamed(app, LONG_PRESSES_ONE)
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
                sendLongPressThenDisconnect(app)
                app.client.send(tapText(INCREMENT_BUTTON_NAME))
                awaitNodeNamed(app, COUNT_AFTER_TAP)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" from a tap after a long press whose client disconnected")
    }

    private fun sendLongPressThenDisconnect(app: SampleAppProcess) {
        val request =
            Request(REQUEST_ID, app.portFile.token, ProtocolVersion.CURRENT, longPressTarget(DISCONNECTED_HOLD_MS))
        val line = (RequestCodec.encode(request) + "\n").toByteArray(StandardCharsets.UTF_8)
        Socket(InetAddress.getLoopbackAddress(), app.portFile.port).use { socket ->
            socket.getOutputStream().write(line)
            Thread.sleep(DISCONNECT_AFTER_MS)
        }
        // The agent notices the disconnect only between hold slices, so a tap sent at once would race the release.
        Thread.sleep(RELEASE_SETTLE_MS)
    }

    private fun longPressTarget(holdMs: Long): Command.LongPress =
        Command.LongPress(TapTarget.ByTag(LONG_TARGET_TAG, index = null), window = null, holdMs = holdMs)

    private fun awaitNodeNamed(
        app: SampleAppProcess,
        name: String,
    ): Boolean = awaitCondition(COUNTER_TIMEOUT_MS) { dumpNodes(app).any { node -> node.name == name } }

    private fun assertLongPressed(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isLongPressed = (outcome as? Response.Outcome.Success)?.result is CommandResult.LongPressed
        assertTrue(isLongPressed, "Long-press answered $result")
    }
}
