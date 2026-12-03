package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val APP_LABEL = "Notes (pid 101)"
private val savedText = TapTarget.ByText("Saved", TextMatch.EXACT, index = null)

class WaitPrinterTest {
    @Test
    fun `prints changed with the node and one decimal of seconds`() {
        val text = waitedText(WaitOutcome.Changed(sampleNode(name = "Count: 1")), elapsedMs = 3_000)

        assertEquals("Changed push button \"Count: 1\" after 3.0s", text)
    }

    @Test
    fun `prints gone and idle with the elapsed time`() {
        val texts = listOf(waitedText(WaitOutcome.Gone, 400), waitedText(WaitOutcome.Idle, 849))

        assertEquals(listOf("Gone after 0.4s", "Idle after 0.8s"), texts)
    }

    @Test
    fun `names what was to disappear when a gone wait gives up`() {
        val wait = waitFor(WaitCondition.Gone(savedText), timeoutMs = 2_500)

        val text = gaveUpText(wait, APP_LABEL, AgentError.Timeout("Timed out"))

        assertEquals("Gave up after 2500ms waiting for \"Saved\" to disappear from $APP_LABEL.", text)
    }

    @Test
    fun `names a tag and a contained text by what they are`() {
        val byTag = waitFor(WaitCondition.Appears(TapTarget.ByTag("spinner", index = null)))
        val containing = waitFor(WaitCondition.Changes(TapTarget.ByText("Count", TextMatch.CONTAINS, index = null)))

        val texts = listOf(byTag, containing).map { wait -> gaveUpText(wait, APP_LABEL, AgentError.Timeout("")) }

        val expected =
            listOf(
                "Gave up after 10s waiting for an element tagged \"spinner\" in $APP_LABEL.",
                "Gave up after 10s waiting for an element containing \"Count\" to change in $APP_LABEL.",
            )
        assertEquals(expected, texts)
    }

    @Test
    fun `shows what is waited for and the whole seconds in the progress line`() {
        val appears = ConditionDraft.OnElement(TargetDraft.Given(savedText), ElementExpectation.Appears)

        val lines = listOf(progressLine(appears, 4_900), progressLine(ConditionDraft.Idle, 0))

        assertEquals(listOf("waiting for \"Saved\"… 4s", "waiting for the app to go idle… 0s"), lines)
    }

    @Test
    fun `names a numbered element by its number in the progress line`() {
        val gone = ConditionDraft.OnElement(TargetDraft.Numbered(3), ElementExpectation.Gone)

        assertEquals("waiting for element 3 to disappear… 1s", progressLine(gone, 1_000))
    }

    private fun waitFor(
        condition: WaitCondition,
        timeoutMs: Long = 10_000,
    ): Command.Wait = Command.Wait(condition, window = null, timeoutMs, pollMs = 100, quietForMs = 300)
}
