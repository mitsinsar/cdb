@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val COUNT_BEFORE_TAP = "Count: 0"
private const val COUNT_AFTER_TAP = "Count: 1"
private const val INCREMENT_BUTTON_NAME = "Increment"
private const val DRAG_STEPS = 10
private const val DRAG_DURATION_MS = 300L
private const val DISCONNECTED_DRAG_DURATION_MS = 5_000L
private const val OUTSIDE_COORDINATE = 5_000.0
private const val OUTSIDE_WINDOW_MESSAGE_PART = "is outside the window"

class DragTest {
    private val card = TapTarget.ByTag(CARD_TAG, index = null)

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `drops the card on the drop zone`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasDropped =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DROP_ZONE_TEXT)
                assertDragged(app.client.send(dragCard(byText(DROP_ZONE_TEXT), DRAG_DURATION_MS)))
                hasNodeNamedWithin(app, DROPPED_TEXT, DROPPED_TIMEOUT_MS)
            }

        assertTrue(hasDropped, "No \"$DROPPED_TEXT\" within $DROPPED_TIMEOUT_MS ms of dragging the card")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a drag whose end is outside the window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val outside = TapTarget.At(OUTSIDE_COORDINATE, OUTSIDE_COORDINATE)

        val (result, boundsBefore, boundsAfter) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DROP_ZONE_TEXT)
                val before = cardBounds(app)
                Triple(app.client.send(dragCard(outside, DRAG_DURATION_MS)), before, cardBounds(app))
            }

        val message = (errorOf(result) as? AgentError.BadRequest)?.message.orEmpty()
        assertTrue(message.contains(OUTSIDE_WINDOW_MESSAGE_PART), "Result: $result")
        assertEquals(boundsBefore, boundsAfter, "The card moved after a refused drag")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a via point outside the window and presses nothing`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val outside = Point(OUTSIDE_COORDINATE, OUTSIDE_COORDINATE)

        val (result, boundsBefore, boundsAfter) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, DROP_ZONE_TEXT)
                val before = cardBounds(app)
                val drag = dragCard(byText(DROP_ZONE_TEXT), DRAG_DURATION_MS).copy(via = listOf(outside))
                Triple(app.client.send(drag), before, cardBounds(app))
            }

        val message = (errorOf(result) as? AgentError.BadRequest)?.message.orEmpty()
        assertTrue(message.startsWith("The via point 5000,5000 $OUTSIDE_WINDOW_MESSAGE_PART"), "Result: $result")
        assertEquals(boundsBefore, boundsAfter, "The card moved after a refused drag")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `leaves no button held when the client disconnects during a drag`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCounted =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COUNT_BEFORE_TAP)
                sendThenDisconnect(app, dragCard(byText(DROP_ZONE_TEXT), DISCONNECTED_DRAG_DURATION_MS))
                app.client.send(tapText(INCREMENT_BUTTON_NAME))
                hasNodeNamedWithin(app, COUNT_AFTER_TAP, COUNTER_TIMEOUT_MS)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" from a tap after a drag whose client disconnected")
    }

    private fun dragCard(
        to: TapTarget,
        durationMs: Long,
    ): Command.Drag = Command.Drag(card, to, window = null, steps = DRAG_STEPS, durationMs = durationMs)

    private fun cardBounds(app: SampleAppProcess): Bounds? =
        dumpNodes(app).firstOrNull { node -> node.testTag == CARD_TAG }?.bounds

    private fun assertDragged(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val isDragged = (outcome as? Response.Outcome.Success)?.result is CommandResult.Dragged
        assertTrue(isDragged, "Drag answered $result")
    }
}
