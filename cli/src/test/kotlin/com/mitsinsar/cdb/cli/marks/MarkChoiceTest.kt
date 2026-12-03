package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val GRID_COLUMNS = 12
private const val GRID_STEP = 15.0
private const val GRID_CELL_SIZE = 10.0

private val firstPopup = NodeLayer(1, LayerKind.POPUP)
private val secondPopup = NodeLayer(2, LayerKind.POPUP)
private val renameItem = inLayer(markButton("Rename", Bounds(300.0, 0.0, 80.0, 30.0)), firstPopup)
private val archiveItem = inLayer(markButton("Archive", Bounds(300.0, 40.0, 80.0, 30.0)), firstPopup)

class MarkChoiceTest {
    @Test
    fun `numbers named tagged and actionable elements in tree order`() {
        val named = markNode("label", name = "Title", bounds = Bounds(0.0, 0.0, 50.0, 20.0))
        val tagged = markNode("panel", bounds = Bounds(0.0, 30.0, 50.0, 20.0)).copy(testTag = "toolbar")
        val actionable = markNode("check box", bounds = Bounds(0.0, 60.0, 20.0, 20.0))
        val plain = markNode("panel", bounds = Bounds(0.0, 90.0, 50.0, 20.0))

        val choice = chooseMarks(markWindow(named, tagged, actionable, plain))

        assertEquals(listOf(named, tagged, actionable), choice.nodes.map { numbered -> numbered.node })
    }

    @Test
    fun `skips window level containers`() {
        val pane = markNode("root pane", name = "Main").copy(children = listOf(markButton("Save")))

        val choice = chooseMarks(markWindow(pane))

        assertEquals(listOf("Save"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `skips elements that are not showing`() {
        val hidden = markButton("Hidden").copy(states = setOf(NodeState.ENABLED))

        val choice = chooseMarks(markWindow(hidden, markButton("Shown", Bounds(0.0, 50.0, 40.0, 20.0))))

        assertEquals(listOf("Shown"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `skips rows below their scroll pane`() {
        val inside = markNode("label", name = "Line 1", bounds = Bounds(0.0, 10.0, 100.0, 20.0))
        val below = markNode("label", name = "Line 9", bounds = Bounds(0.0, 120.0, 100.0, 20.0))
        val list =
            markNode("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(inside, below))

        val choice = chooseMarks(markWindow(list))

        assertEquals(listOf(null, "Line 1"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `keeps a row partly inside its scroll pane with its visible box`() {
        val partly = markNode("label", name = "Line 5", bounds = Bounds(0.0, 90.0, 100.0, 20.0))
        val list = markNode("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(partly))

        val choice = chooseMarks(markWindow(list))

        assertEquals(Bounds(0.0, 90.0, 100.0, 10.0), choice.nodes.last().visibleBox)
    }

    @Test
    fun `skips an element smaller than four pixels once clipped`() {
        val sliver = markNode("label", name = "Line 6", bounds = Bounds(0.0, 97.0, 100.0, 20.0))
        val list = markNode("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(sliver))

        val choice = chooseMarks(markWindow(list))

        assertEquals(listOf("scroll pane"), choice.nodes.map { numbered -> numbered.node.role })
    }

    @Test
    fun `skips a button's own text`() {
        val text = markNode("label", name = "Save", bounds = Bounds(4.0, 4.0, 30.0, 12.0))
        val save = markButton("Save file", children = listOf(text))

        val choice = chooseMarks(markWindow(save))

        assertEquals(listOf("Save file"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `skips a wrapper in the same place as its numbered parent`() {
        val wrapper = markNode("panel", bounds = Bounds(0.5, 0.0, 80.0, 30.0)).copy(testTag = "save-wrapper")
        val save = markButton("Save", children = listOf(wrapper))

        val choice = chooseMarks(markWindow(save))

        assertEquals(listOf("Save"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `keeps an unnamed text field`() {
        val field = markNode("text", bounds = Bounds(0.0, 0.0, 200.0, 40.0))

        val choice = chooseMarks(markWindow(field))

        assertEquals(listOf("text"), choice.nodes.map { numbered -> numbered.node.role })
    }

    @Test
    fun `stops at the limit and counts the rest`() {
        val buttons = (0 until 5).map { index -> markButton("Button $index", Bounds(0.0, index * 30.0, 80.0, 20.0)) }

        val choice = chooseMarks(markWindow(*buttons.toTypedArray()), limit = 3)

        assertEquals(listOf("Button 0", "Button 1", "Button 2"), choice.nodes.map { numbered -> numbered.node.name })
        assertEquals(2, choice.unnumberedCount)
    }

    @Test
    fun `numbers from one`() {
        val choice = chooseMarks(markWindow(markButton("A"), markButton("B", Bounds(0.0, 40.0, 80.0, 30.0))))

        assertEquals(listOf(1, 2), choice.nodes.map { numbered -> numbered.number })
    }

    @Test
    fun `numbers the topmost layer first`() {
        val confirm = inLayer(markButton("Confirm", Bounds(300.0, 100.0, 80.0, 30.0)), secondPopup)

        val choice = chooseMarks(markWindow(markButton("Increment"), renameItem, confirm))

        assertEquals(listOf("Confirm", "Rename", "Increment"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `keeps tree order within a layer`() {
        val choice = chooseMarks(markWindow(markButton("Increment"), renameItem, archiveItem))

        assertEquals(listOf("Rename", "Archive", "Increment"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `keeps an open menu's items under the cap`() {
        val content = (0..MARKS_MAX).map { index -> markButton("Button $index", gridCell(index)) }

        val choice = chooseMarks(markWindow(*content.toTypedArray(), renameItem, archiveItem))

        val firstTwo = choice.nodes.take(2).map { numbered -> numbered.number to numbered.node.name }
        assertEquals(listOf(1 to "Rename", 2 to "Archive"), firstTwo)
    }

    @Test
    fun `numbers a window without layers as before`() {
        val save = markButton("Save")
        val cancel = markButton("Cancel", Bounds(0.0, 40.0, 80.0, 30.0))

        val choice = chooseMarks(markWindow(save, cancel))

        assertEquals(listOf("Save", "Cancel"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `leaves an element under an open menu unnumbered`() {
        val beneath = markButton("Beneath", Bounds(310.0, 10.0, 40.0, 20.0))

        val choice = chooseMarks(markWindow(markButton("Increment"), beneath, openMenu()))

        assertEquals(listOf("Rename", "Archive", "Increment"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `numbers an element partly under an open menu`() {
        val partly = markButton("Partly", Bounds(220.0, 10.0, 100.0, 20.0))

        val choice = chooseMarks(markWindow(partly, openMenu()))

        assertEquals(listOf("Rename", "Archive", "Partly"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `leaves an element unnumbered when an open menu covers its centre`() {
        val remove = markButton("Remove item", Bounds(300.0, 20.0, 100.0, 40.0))

        val choice = chooseMarks(markWindow(remove, openMenu()))

        assertEquals(listOf("Rename", "Archive"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `numbers only the dialog while one is open`() {
        val dialogLayer = NodeLayer(1, LayerKind.DIALOG)
        val remove = inLayer(markButton("Remove", Bounds(150.0, 120.0, 80.0, 30.0)), dialogLayer)
        val dialog = inLayer(markNode("panel", bounds = Bounds(100.0, 100.0, 200.0, 100.0)), dialogLayer)

        val choice = chooseMarks(markWindow(markButton("Increment"), dialog.copy(children = listOf(remove))))

        assertEquals(listOf("Remove"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `keeps the full bounds in the marked element`() {
        val partly = markNode("label", name = "Line 5", bounds = Bounds(0.0, 90.0, 100.0, 20.0))
        val list = markNode("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(partly))

        val marks = chooseMarks(markWindow(list)).toMarkSet(window = 0)

        assertEquals(
            Mark(2, MarkedElement("label", "Line 5", null, 0, Bounds(0.0, 90.0, 100.0, 20.0))),
            marks.marks.last(),
        )
    }

    private fun gridCell(index: Int): Bounds =
        Bounds(
            x = (index % GRID_COLUMNS) * GRID_STEP,
            y = (index / GRID_COLUMNS) * GRID_STEP,
            width = GRID_CELL_SIZE,
            height = GRID_CELL_SIZE,
        )

    private fun openMenu(): UiNode {
        val root = inLayer(markNode("panel", bounds = Bounds(0.0, 0.0, 400.0, 300.0)), firstPopup)
        return root.copy(children = listOf(renameItem, archiveItem))
    }
}
