@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val LATE_BUTTON_PROPERTY = "cdb.sample.lateButtonMs"
private const val LATE_BUTTON_TEXT = "Late button"
private const val LATE_FIELD_LABEL = "Late field"
private const val TAPPED_LINE = "cdb-sample: late button tapped"
private const val TYPED_TEXT = "arrived"
private const val APPEARS_WITHIN_WAIT_MS = 1_500L
private const val APPEARS_LATE_MS = 5_000L
private const val SHORT_WAIT_MS = 300L
private const val ANSWERED_WELL_BEFORE_APPEARING_MS = 3_000L
private const val SECOND_TAP_CHECK_MS = 1_000L

private data class LateSample(
    val sample: SampleAppBuild,
    val cdbHome: Path,
    val appearsAfterMs: Long,
)

class TargetWaitTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `taps an element that appears within the default wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLateElements(LateSample(sample, cdbHome, APPEARS_WITHIN_WAIT_MS)) { app ->
            assertAbsentNow(app, byText(LATE_BUTTON_TEXT))
            val tap = Command.Tap(byText(LATE_BUTTON_TEXT), window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)

            val result = app.client.send(tap)

            assertTrue(successOf(result) is CommandResult.Tapped, "Tap answered $result")
            assertEquals(TAPPED_LINE, app.awaitOutputLine(TAPPED_LINE))
            assertFalse(hasSecondTappedLine(app), "The button was tapped more than once")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `misses an element that appears later than the wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLateElements(LateSample(sample, cdbHome, APPEARS_LATE_MS)) { app ->
            val tap = Command.Tap(byText(LATE_BUTTON_TEXT), window = null, targetWaitMs = SHORT_WAIT_MS)
            val startedAtMs = System.currentTimeMillis()

            val result = app.client.send(tap)

            val elapsedMs = System.currentTimeMillis() - startedAtMs
            assertNotFoundWithClosest(result)
            assertTrue(elapsedMs < ANSWERED_WELL_BEFORE_APPEARING_MS, "Answered after $elapsedMs ms")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `misses at once when there is no wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLateElements(LateSample(sample, cdbHome, APPEARS_LATE_MS)) { app ->
            val result = app.client.send(Command.Tap(byText(LATE_BUTTON_TEXT), window = null, targetWaitMs = 0))

            assertNotFoundWithClosest(result)
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `types into a field that appears within the wait`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withLateElements(LateSample(sample, cdbHome, APPEARS_WITHIN_WAIT_MS)) { app ->
            assertAbsentNow(app, byText(LATE_FIELD_LABEL))
            val field = byText(LATE_FIELD_LABEL)
            val type = Command.Type(TYPED_TEXT, field, window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS)

            val result = app.client.send(type)

            assertTrue(successOf(result) is CommandResult.Typed, "Type answered $result")
            assertEquals(TYPED_TEXT, awaitFieldValue(app, LATE_FIELD_LABEL, TYPED_TEXT))
        }
    }

    private fun assertAbsentNow(
        app: SampleAppProcess,
        target: TapTarget,
    ) {
        val result = app.client.send(Command.Tap(target, window = null, targetWaitMs = 0))
        assertTrue(errorOf(result) is AgentError.NotFound, "The element was already there: $result")
    }

    private fun assertNotFoundWithClosest(result: ClientResult) {
        val error = errorOf(result) as? AgentError.NotFound
        assertTrue(error != null && error.closest.isNotEmpty(), "Result: $result")
    }

    private fun hasSecondTappedLine(app: SampleAppProcess): Boolean =
        awaitCondition(SECOND_TAP_CHECK_MS) { tappedLineCount(app) > 1 }

    private fun tappedLineCount(app: SampleAppProcess): Int =
        Files.readAllLines(app.stdoutFile).count { line -> line.startsWith(TAPPED_LINE) }

    private fun <T> withLateElements(
        late: LateSample,
        action: (SampleAppProcess) -> T,
    ): T {
        val options = SampleAppOptions(systemProperties = mapOf(LATE_BUTTON_PROPERTY to late.appearsAfterMs.toString()))
        return SampleAppProcess.start(late.sample, late.cdbHome, options).use { app ->
            app.awaitReady()
            action(app)
        }
    }
}
