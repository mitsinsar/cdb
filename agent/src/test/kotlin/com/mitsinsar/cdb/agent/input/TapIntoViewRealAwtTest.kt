package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.protocol.request.Command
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
        val command =
            TapCommand(InViewPointer(edtTargetPointerOnFrame(treeReader), scrollIntoViewOver(treeReader, input)))

        val outcome = command.handle(Command.Tap(exactText("Save"), window = null), ClientLink { false })

        assertEquals(Outcome.Success(CommandResult.Tapped(saveRowAt(INSIDE_PANE_Y), 1)), outcome)
        assertEquals(1, input.pressCount)
    }

    private fun edtTargetPointerOnFrame(treeReader: ScriptedTreeReader): EdtTargetPointer {
        val planner = PointerPlanner(treeReader, noScreenMenuBars) { frame }
        return EdtTargetPointer(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            TargetPointer(planner, input.events),
            PointingRetries(FocusAnnouncementRetry({ 0L }, { }), instantTargetWait()),
        )
    }
}
