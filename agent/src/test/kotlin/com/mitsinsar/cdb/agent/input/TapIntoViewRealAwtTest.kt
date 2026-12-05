package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import javax.swing.JFrame

private const val BELOW_PANE_Y = 300.0
private const val INSIDE_PANE_Y = 50.0
private const val FRAME_SIZE = 200

@Tag("real-awt")
class TapIntoViewRealAwtTest {
    private val frame = JFrame("cdb sample").apply { setSize(FRAME_SIZE, FRAME_SIZE) }
    private val input = RecordedInput()

    @AfterEach
    fun disposeFrame() {
        frame.dispose()
    }

    @Test
    fun `taps once after scrolling the target into view`() {
        val reads = listOf(BELOW_PANE_Y, BELOW_PANE_Y, INSIDE_PANE_Y).map(::paneReadWithSaveAt)
        val treeReader = ScriptedTreeReader(reads)
        val command = TapCommand(inViewPointerOn(frame, treeReader, input))

        val outcome = command.handle(Command.Tap(exactText("Save"), window = null), ClientLink { false })

        assertEquals(Outcome.Success(CommandResult.Tapped(saveRowAt(INSIDE_PANE_Y), 1)), outcome)
        assertEquals(1, input.pressCount)
    }

    @Test
    fun `presses nothing when the client leaves while the target scrolls into view`() {
        val reads = listOf(BELOW_PANE_Y, BELOW_PANE_Y, INSIDE_PANE_Y).map(::paneReadWithSaveAt)
        val command = TapCommand(inViewPointerOn(frame, ScriptedTreeReader(reads), input))

        val outcome = command.handle(Command.Tap(exactText("Save"), window = null), ClientLink { input.wheelCount > 0 })

        assertEquals(Outcome.Failure(clientLeftScrollingError(1)), outcome)
        assertEquals(0, input.pressCount)
    }

    @Test
    fun `taps the indexed match in tree order after earlier matches scroll out`() {
        val scrolledOut = paneReadWithSavesAt(110.0, 140.0, 170.0)
        val scrolled = paneReadWithSavesAt(-30.0, 10.0, 40.0)
        val treeReader = ScriptedTreeReader(listOf(scrolledOut, scrolledOut, scrolled))
        val command = TapCommand(inViewPointerOn(frame, treeReader, input))
        val secondSave = TapTarget.ByText("Save", TextMatch.EXACT, index = 1)

        val outcome = command.handle(Command.Tap(secondSave, window = null), ClientLink { false })

        assertEquals(Outcome.Success(CommandResult.Tapped(saveRowAt(10.0), 1)), outcome)
        assertEquals(1, input.pressCount)
    }
}
