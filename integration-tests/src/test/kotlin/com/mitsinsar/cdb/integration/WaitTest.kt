@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.AgentClient
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

private const val UI_DELAY_PROPERTY = "cdb.sample.uiDelayMs"
private const val UI_DELAY_MS = "3000"
private const val UI_START_TIMEOUT_MS = 9_000L
private const val BUSY_TIMEOUT_MS = 1_500L
private const val TAP_INTERVAL_MS = 300L
private val dialogWindow = WindowSelector.ByTitle(DIALOG_TITLE)

class WaitTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `waits for a label that appears later`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withReadyApp(sample, cdbHome) { app ->
                app.client.send(tapText("Show later"))
                app.client.send(waitFor(WaitCondition.Appears(byText("Shown later"))))
            }

        assertEquals("Shown later", (waitedOf(result) as? WaitOutcome.Found)?.node?.name, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `waits for a label to disappear`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withReadyApp(sample, cdbHome) { app ->
                app.client.send(tapText("Hide label"))
                app.client.send(waitFor(WaitCondition.Gone(byText("Hide me"))))
            }

        assertEquals(WaitOutcome.Gone, waitedOf(result), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `finds a list row that scrolls into view`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withReadyApp(sample, cdbHome) { app ->
                app.client.send(tapText("Scroll later"))
                app.client.send(waitFor(WaitCondition.Appears(byText("Row 40"))))
            }

        assertEquals("Row 40", (waitedOf(result) as? WaitOutcome.Found)?.node?.name, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports a changed counter`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withReadyApp(sample, cdbHome, ::waitForCounterChange)

        val changedName = (waitedOf(result) as? WaitOutcome.Changed)?.node?.name.orEmpty()
        assertTrue(changedName.startsWith("Count: ") && changedName != "Count: 0", "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `goes idle when nothing animates`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result = withReadyApp(sample, cdbHome) { app -> app.client.send(waitFor(WaitCondition.Idle)) }

        assertEquals(WaitOutcome.Idle, waitedOf(result), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `times out busy while the spinner animates`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withReadyApp(sample, cdbHome) { app ->
                app.client.send(tapText("Animate"))
                app.client.send(waitFor(WaitCondition.Idle, WaitOptions(timeoutMs = BUSY_TIMEOUT_MS)))
            }

        assertNotNull((errorOf(result) as? AgentError.Timeout)?.busy, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `keeps waiting until the ui starts`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val options = SampleAppOptions(systemProperties = mapOf(UI_DELAY_PROPERTY to UI_DELAY_MS))
        val (isUiStartedAtSend, result) =
            SampleAppProcess.start(sample, cdbHome, options).use { app ->
                val isUiStarted = isUiStarted(app)
                val waitOptions = WaitOptions(timeoutMs = UI_START_TIMEOUT_MS)
                isUiStarted to app.client.send(waitFor(WaitCondition.Appears(byText("Increment")), waitOptions))
            }

        assertFalse(isUiStartedAtSend, "The wait was sent after the ui started")
        assertEquals("Increment", (waitedOf(result) as? WaitOutcome.Found)?.node?.name, "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `goes idle once a delayed ui shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val options = SampleAppOptions(systemProperties = mapOf(UI_DELAY_PROPERTY to UI_DELAY_MS))
        val (isUiStartedAtSend, result) =
            SampleAppProcess.start(sample, cdbHome, options).use { app ->
                val isUiStarted = isUiStarted(app)
                isUiStarted to
                    app.client.send(waitFor(WaitCondition.Idle, WaitOptions(timeoutMs = UI_START_TIMEOUT_MS)))
            }

        assertFalse(isUiStartedAtSend, "The wait was sent after the ui started")
        assertEquals(WaitOutcome.Idle, waitedOf(result), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `counts a closed window as gone`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (opened, closed) =
            withReadyApp(sample, cdbHome) { app ->
                app.client.send(tapText("Open dialog"))
                val opened = app.client.send(waitFor(WaitCondition.Appears(byText("In dialog")), inDialog()))
                app.client.send(tapText("Close", dialogWindow))
                opened to app.client.send(waitFor(WaitCondition.Gone(byText("In dialog")), inDialog()))
            }

        assertTrue(waitedOf(opened) is WaitOutcome.Found, "Opening the dialog: $opened")
        assertEquals(WaitOutcome.Gone, waitedOf(closed), "Closing the dialog: $closed")
    }

    private fun inDialog(): WaitOptions = WaitOptions(window = dialogWindow)

    private fun <T> withReadyApp(
        sample: SampleAppBuild,
        cdbHome: Path,
        use: (SampleAppProcess) -> T,
    ): T =
        SampleAppProcess.start(sample, cdbHome).use { app ->
            app.awaitReady()
            val composed = app.client.send(waitFor(WaitCondition.Appears(byText("Increment"))))
            check(waitedOf(composed) is WaitOutcome.Found) { "The sample showed no \"Increment\": $composed" }
            use(app)
        }

    private fun waitForCounterChange(app: SampleAppProcess): ClientResult {
        val counter = TapTarget.ByText("Count", TextMatch.CONTAINS, index = null)
        val change =
            AgentClient(app.portFile).use { waitingClient ->
                val pending =
                    CompletableFuture.supplyAsync {
                        waitingClient.send(
                            waitFor(WaitCondition.Changes(counter)),
                        )
                    }
                tapUntilDone(app, pending)
                pending.get(WAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            }
        return change
    }

    // The wait takes its baseline at an unknown moment, so tapping repeatedly guarantees a change after it.
    private fun tapUntilDone(
        app: SampleAppProcess,
        pending: CompletableFuture<ClientResult>,
    ) {
        awaitCondition(WAIT_TIMEOUT_MS) {
            app.client.send(tapText("Increment"))
            awaitCondition(TAP_INTERVAL_MS) { pending.isDone }
        }
    }

    private fun isUiStarted(app: SampleAppProcess): Boolean {
        val info = (app.client.send(Command.Info) as? ClientResult.Answered)?.outcome
        val result = (info as? Response.Outcome.Success)?.result
        return (result as? CommandResult.InfoResult)?.isUiStarted ?: true
    }
}
