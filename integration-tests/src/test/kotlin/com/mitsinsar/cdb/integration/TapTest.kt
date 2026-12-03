@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val BUTTON_NAME = "Increment"
private const val BUTTON_TAG = "increment"
private const val MISSPELLED_BUTTON_NAME = "Incremnt"
private const val COUNT_BEFORE_TAP = "Count: 0"
private const val COUNT_AFTER_TAP = "Count: 1"

class TapTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `increments the counter when the button is tapped`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCounted =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COUNT_BEFORE_TAP)
                assertTapped(app.client.send(tapByText(BUTTON_NAME)))
                awaitCount(app)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" within $COUNTER_TIMEOUT_MS ms of tapping $BUTTON_NAME")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps by test tag`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCounted =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COUNT_BEFORE_TAP)
                assertTapped(app.client.send(tapByTag(BUTTON_TAG)))
                awaitCount(app)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" within $COUNTER_TIMEOUT_MS ms of tapping the tag $BUTTON_TAG")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps window coordinates`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCounted =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                val buttonCenter = awaitNamedNode(app, BUTTON_NAME).bounds.center
                assertTapped(app.client.send(tapAt(buttonCenter.x, buttonCenter.y)))
                awaitCount(app)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" within $COUNTER_TIMEOUT_MS ms of tapping the button centre")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports closest matches when no element has the text`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, BUTTON_NAME)
                app.client.send(tapByText(MISSPELLED_BUTTON_NAME))
            }

        val closest = ((failureOf(result) as? AgentError.NotFound)?.closest).orEmpty()
        assertTrue(closest.contains(BUTTON_NAME), "Expected NotFound containing $BUTTON_NAME, got $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `says the element is missing when no element has the text`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, BUTTON_NAME)
                app.client.send(tapByText(MISSPELLED_BUTTON_NAME))
            }

        assertEquals(MissingSubject.ELEMENT, (failureOf(result) as? AgentError.NotFound)?.subject, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports a window miss with closest titles when no window matches`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                val target = TapTarget.ByText(BUTTON_NAME, TextMatch.EXACT, index = null)
                app.client.send(Command.Tap(target, WindowSelector.ByTitle(MISSPELLED_WINDOW_TITLE)))
            }

        val windowMiss = AgentError.NotFound(closest = listOf(SAMPLE_WINDOW_TITLE), subject = MissingSubject.WINDOW)
        assertEquals(ClientResult.Answered(Response.Outcome.Failure(windowMiss)), result)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers with the tapped node`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, BUTTON_NAME)
                app.client.send(tapByText(BUTTON_NAME))
            }

        val tapped = (result as? ClientResult.Answered)?.outcome as? Response.Outcome.Success
        assertEquals(BUTTON_NAME, (tapped?.result as? CommandResult.Tapped)?.node?.name, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses coordinates outside the window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, BUTTON_NAME)
                app.client.send(tapAt(x = -1.0, y = -1.0))
            }

        assertTrue(failureOf(result) is AgentError.BadRequest, "Expected BadRequest, got $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps an element by its mark`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val hasCounted =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                awaitNamedNode(app, COUNT_BEFORE_TAP)
                assertTapped(app.client.send(tapByMark(awaitNamedNode(app, BUTTON_NAME))))
                awaitCount(app)
            }

        assertTrue(hasCounted, "No \"$COUNT_AFTER_TAP\" within $COUNTER_TIMEOUT_MS ms of tapping the mark")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a mark whose element changed`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                val countLabel = awaitNamedNode(app, COUNT_BEFORE_TAP)
                assertTapped(app.client.send(tapByText(BUTTON_NAME)))
                assertTrue(awaitCount(app), "No \"$COUNT_AFTER_TAP\" within $COUNTER_TIMEOUT_MS ms")
                app.client.send(tapByMark(countLabel))
            }

        val closest = ((failureOf(result) as? AgentError.NotFound)?.closest).orEmpty()
        assertTrue(closest.contains(COUNT_AFTER_TAP), "Expected NotFound containing $COUNT_AFTER_TAP, got $result")
    }

    private fun assertTapped(result: ClientResult) {
        val outcome = (result as? ClientResult.Answered)?.outcome
        assertTrue((outcome as? Response.Outcome.Success)?.result is CommandResult.Tapped, "Tap answered $result")
    }

    private fun tapAt(
        x: Double,
        y: Double,
    ): Command.Tap = Command.Tap(TapTarget.At(x, y), window = null)

    private fun tapByText(text: String): Command.Tap =
        Command.Tap(TapTarget.ByText(text, TextMatch.EXACT, index = null), window = null)

    private fun tapByMark(node: UiNode): Command.Tap {
        val element = MarkedElement(node.role, node.name, node.testTag, node.windowIndex, node.bounds)
        return Command.Tap(TapTarget.ByMark(1, element), window = null)
    }

    private fun tapByTag(tag: String): Command.Tap = Command.Tap(TapTarget.ByTag(tag, index = null), window = null)

    private fun awaitCount(app: SampleAppProcess): Boolean =
        hasNodeNamedWithin(app, COUNT_AFTER_TAP, COUNTER_TIMEOUT_MS)

    private fun failureOf(result: ClientResult): AgentError? =
        ((result as? ClientResult.Answered)?.outcome as? Response.Outcome.Failure)?.error
}
