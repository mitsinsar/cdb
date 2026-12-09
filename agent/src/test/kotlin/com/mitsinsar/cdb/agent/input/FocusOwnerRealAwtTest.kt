package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.awt.Component
import javax.swing.JFrame
import javax.swing.JTextField

private const val BELOW_PANE_Y = 300.0
private const val INSIDE_PANE_Y = 50.0
private const val FRAME_SIZE = 200
private const val UNFOCUSED_READS_AFTER_CLICK = 4

@Tag("real-awt")
class FocusOwnerRealAwtTest {
    private val field = JTextField()

    // A window that is never shown has no focus owner of its own.
    private val frame =
        object : JFrame("cdb sample") {
            override fun getMostRecentFocusOwner(): Component = field
        }.apply { setSize(FRAME_SIZE, FRAME_SIZE) }
    private val input = RecordedInput()
    private val recompositionWait = RecompositionWait({ RecomposerRead.Unavailable }, { 0L }, { })

    @AfterEach
    fun disposeFrame() {
        frame.dispose()
    }

    @Test
    fun `reports the steps scrolled to click the element that takes the keys`() {
        val focusedRow = saveRowAt(INSIDE_PANE_Y).let { row -> row.copy(states = row.states + NodeState.FOCUSED) }
        val reads = listOf(BELOW_PANE_Y, BELOW_PANE_Y, INSIDE_PANE_Y, INSIDE_PANE_Y).map(::paneReadWithSaveAt)
        val treeReader = ScriptedTreeReader(reads + completeReadOf(scrollPane(paneViewport, focusedRow)))
        val settledClick =
            SettledClick(inViewPointerOn(frame, treeReader, input), recompositionWait, instantTargetWait())
        val sources = FocusSources(EdtRunner(EDT_TIMEOUT_MS, System::nanoTime), treeReader, instantTargetWait())
        val focusOwner = FocusOwner(sources, settledClick)

        val lookup = focusOwner.find(focusRequest())

        assertEquals(FocusLookup.Found(field, saveRowAt(INSIDE_PANE_Y), 1), lookup)
    }

    @Test
    fun `takes a clicked element that shows its focus a moment after the click`() {
        val focusedRow = saveRowAt(INSIDE_PANE_Y).let { row -> row.copy(states = row.states + NodeState.FOCUSED) }
        val unfocusedReads = List(UNFOCUSED_READS_AFTER_CLICK) { paneReadWithSaveAt(INSIDE_PANE_Y) }
        val treeReader = ScriptedTreeReader(unfocusedReads + completeReadOf(scrollPane(paneViewport, focusedRow)))
        val settledClick =
            SettledClick(inViewPointerOn(frame, treeReader, input), recompositionWait, instantTargetWait())
        val sources = FocusSources(EdtRunner(EDT_TIMEOUT_MS, System::nanoTime), treeReader, instantTargetWait())
        val focusOwner = FocusOwner(sources, settledClick)

        val lookup = focusOwner.find(focusRequest())

        assertEquals(FocusLookup.Found(field, saveRowAt(INSIDE_PANE_Y), 0), lookup)
    }

    private fun focusRequest(): FocusRequest =
        FocusRequest(
            exactText("Save"),
            window = null,
            NO_FOCUS_TO_TYPE_MESSAGE,
            TargetWaitRequest(TEST_TARGET_WAIT_MS, ClientLink { false }),
            scrollIntoView = true,
        )
}
