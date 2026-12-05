package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val saveNode =
    UiNode("push button", "Save", null, emptySet(), null, Bounds(0.0, 500.0, 80.0, 30.0), null, 0, emptyList())

class ScrollIntoViewCommandTest {
    @TempDir
    lateinit var home: Path

    private val harness by lazy {
        GestureCommandHarness(home, { runner -> PointerGestureCommand(runner, TAP_KIND, NO_PROGRESS) })
    }

    @Test
    fun `taps after scrolling and says so`() {
        val run = harness.run(listOf("tap", "Save")) { answered(CommandResult.Tapped(saveNode, scrolledSteps = 6)) }

        assertEquals("Tapped push button \"Save\" at 40,515 after scrolling 6 steps\n", run.result.stdout)
    }

    @Test
    fun `says nothing about scrolling when the tap did not scroll`() {
        val run = harness.run(listOf("tap", "Save")) { answered(CommandResult.Tapped(saveNode)) }

        assertEquals("Tapped push button \"Save\" at 40,515\n", run.result.stdout)
    }

    @Test
    fun `sends no scroll with --no-scroll`() {
        val run = harness.run(listOf("tap", "Save", "--no-scroll")) { answered(CommandResult.Tapped(saveNode)) }

        val target = TapTarget.ByText("Save", TextMatch.EXACT, index = null)
        val expected = Command.Tap(target, null, DEFAULT_TARGET_WAIT_MS, scrollIntoView = false)
        assertEquals(listOf<Command>(expected), run.sent)
    }

    @Test
    fun `scrolls by default`() {
        val run = harness.run(listOf("tap", "Save")) { answered(CommandResult.Tapped(saveNode)) }

        assertEquals(true, (run.sent.single() as Command.Tap).scrollIntoView)
    }

    @Test
    fun `explains a target that stayed scrolled out`() {
        val stuck = AgentError.NotFound(emptyList(), MissingSubject.ELEMENT, NotFoundReason.STILL_SCROLLED_OUT, 50)

        val run = harness.run(listOf("tap", "Save")) { failed(stuck) }

        assertEquals(ExitCode.CHECK_FAILED.value, run.result.statusCode)
        assertEquals("\"Save\" is scrolled out and 50 steps did not bring it into view\n", run.result.stderr)
    }

    @Test
    fun `prints the json result with the scrolled steps`() {
        val tapped = CommandResult.Tapped(saveNode, scrolledSteps = 6)

        val run = harness.run(listOf("tap", "Save", "--json")) { answered(tapped) }

        assertEquals(CommandResultCodec.encode(tapped) + "\n", run.result.stdout)
    }
}
