package dev.cdb.cli.marks

import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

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
    fun `keeps the full bounds in the marked element`() {
        val partly = markNode("label", name = "Line 5", bounds = Bounds(0.0, 90.0, 100.0, 20.0))
        val list = markNode("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(partly))

        val marks = chooseMarks(markWindow(list)).toMarkSet(window = 0)

        assertEquals(
            Mark(2, MarkedElement("label", "Line 5", null, 0, Bounds(0.0, 90.0, 100.0, 20.0))),
            marks.marks.last(),
        )
    }
}
