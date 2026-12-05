package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_DURATION_MS
import com.mitsinsar.cdb.protocol.request.DRAG_DEFAULT_STEPS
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
class DragIntoViewRealAwtTest {
    private val frame = JFrame("cdb sample").apply { setSize(FRAME_SIZE, FRAME_SIZE) }
    private val input = RecordedInput()
    private val bin = namedNode("Bin")

    @AfterEach
    fun disposeFrame() {
        frame.dispose()
    }

    @Test
    fun `waits for the other drag end before scrolling the first into view`() {
        val withoutBin = completeReadOf(scrollPane(paneViewport, saveRowAt(BELOW_PANE_Y)))
        val reads = listOf(withoutBin, withoutBin, saveAndBinRead(BELOW_PANE_Y), saveAndBinRead(BELOW_PANE_Y))
        val command = dragCommandOver(ScriptedTreeReader(reads + saveAndBinRead(INSIDE_PANE_Y)))

        val outcome = command.handle(dragFromSaveToBin(), ClientLink { false })

        assertEquals(Outcome.Success(CommandResult.Dragged(saveRowAt(INSIDE_PANE_Y), bin, 1)), outcome)
    }

    @Test
    fun `drags after scrolling a drag end into view`() {
        val reads = listOf(BELOW_PANE_Y, BELOW_PANE_Y, INSIDE_PANE_Y).map(::saveAndBinRead)
        val command = dragCommandOver(ScriptedTreeReader(reads))

        val outcome = command.handle(dragFromSaveToBin(), ClientLink { false })

        assertEquals(Outcome.Success(CommandResult.Dragged(saveRowAt(INSIDE_PANE_Y), bin, 1)), outcome)
        assertEquals(1, input.pressCount)
    }

    @Test
    fun `presses nothing when the client leaves while a drag end scrolls into view`() {
        val reads = listOf(BELOW_PANE_Y, BELOW_PANE_Y, INSIDE_PANE_Y).map(::saveAndBinRead)
        val command = dragCommandOver(ScriptedTreeReader(reads))

        val outcome = command.handle(dragFromSaveToBin(), ClientLink { input.wheelCount > 0 })

        assertEquals(Outcome.Failure(clientLeftScrollingError(1)), outcome)
        assertEquals(0, input.pressCount)
    }

    @Test
    fun `drags from the indexed match in tree order after earlier matches scroll out`() {
        val scrolledOut = completeReadOf(bin, scrollPane(paneViewport, *savesAt(110.0, 140.0, 170.0)))
        val scrolled = completeReadOf(bin, scrollPane(paneViewport, *savesAt(-30.0, 10.0, 40.0)))
        val command = dragCommandOver(ScriptedTreeReader(listOf(scrolledOut, scrolledOut, scrolled)))
        val fromSecondSave = dragFromSaveToBin().copy(from = TapTarget.ByText("Save", TextMatch.EXACT, index = 1))

        val outcome = command.handle(fromSecondSave, ClientLink { false })

        assertEquals(Outcome.Success(CommandResult.Dragged(saveRowAt(10.0), bin, 1)), outcome)
    }

    private fun savesAt(vararg rowYs: Double) = rowYs.map(::saveRowAt).toTypedArray()

    private fun saveAndBinRead(saveY: Double) = completeReadOf(bin, scrollPane(paneViewport, saveRowAt(saveY)))

    private fun dragCommandOver(treeReader: ScriptedTreeReader): DragCommand =
        DragCommand(inViewPointerOn(frame, treeReader, input), DragSteps(input.events) { })

    private fun dragFromSaveToBin(): Command.Drag =
        Command.Drag(
            exactText("Save"),
            exactText("Bin"),
            window = null,
            DRAG_DEFAULT_STEPS,
            DRAG_DEFAULT_DURATION_MS,
            targetWaitMs = TEST_TARGET_WAIT_MS,
        )
}
