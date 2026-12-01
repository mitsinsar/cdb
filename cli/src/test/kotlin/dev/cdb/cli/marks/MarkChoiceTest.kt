package dev.cdb.cli.marks

import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.NodeState
import dev.cdb.protocol.tree.UiNode
import dev.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MarkChoiceTest {
    @Test
    fun `numbers named tagged and actionable elements in tree order`() {
        val named = node("label", name = "Title", bounds = Bounds(0.0, 0.0, 50.0, 20.0))
        val tagged = node("panel", bounds = Bounds(0.0, 30.0, 50.0, 20.0)).copy(testTag = "toolbar")
        val actionable = node("check box", bounds = Bounds(0.0, 60.0, 20.0, 20.0))
        val plain = node("panel", bounds = Bounds(0.0, 90.0, 50.0, 20.0))

        val choice = chooseMarks(window(named, tagged, actionable, plain))

        assertEquals(listOf(named, tagged, actionable), choice.nodes.map { numbered -> numbered.node })
    }

    @Test
    fun `skips window level containers`() {
        val pane = node("root pane", name = "Main").copy(children = listOf(button("Save")))

        val choice = chooseMarks(window(pane))

        assertEquals(listOf("Save"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `skips elements that are not showing`() {
        val hidden = button("Hidden").copy(states = setOf(NodeState.ENABLED))

        val choice = chooseMarks(window(hidden, button("Shown", Bounds(0.0, 50.0, 40.0, 20.0))))

        assertEquals(listOf("Shown"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `skips rows below their scroll pane`() {
        val inside = node("label", name = "Line 1", bounds = Bounds(0.0, 10.0, 100.0, 20.0))
        val below = node("label", name = "Line 9", bounds = Bounds(0.0, 120.0, 100.0, 20.0))
        val list = node("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(inside, below))

        val choice = chooseMarks(window(list))

        assertEquals(listOf(null, "Line 1"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `keeps a row partly inside its scroll pane with its visible box`() {
        val partly = node("label", name = "Line 5", bounds = Bounds(0.0, 90.0, 100.0, 20.0))
        val list = node("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(partly))

        val choice = chooseMarks(window(list))

        assertEquals(Bounds(0.0, 90.0, 100.0, 10.0), choice.nodes.last().visibleBox)
    }

    @Test
    fun `skips an element smaller than four pixels once clipped`() {
        val sliver = node("label", name = "Line 6", bounds = Bounds(0.0, 97.0, 100.0, 20.0))
        val list = node("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(sliver))

        val choice = chooseMarks(window(list))

        assertEquals(listOf("scroll pane"), choice.nodes.map { numbered -> numbered.node.role })
    }

    @Test
    fun `skips a button's own text`() {
        val text = node("label", name = "Save", bounds = Bounds(4.0, 4.0, 30.0, 12.0))
        val save = button("Save file", children = listOf(text))

        val choice = chooseMarks(window(save))

        assertEquals(listOf("Save file"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `skips a wrapper in the same place as its numbered parent`() {
        val wrapper = node("panel", bounds = Bounds(0.5, 0.0, 80.0, 30.0)).copy(testTag = "save-wrapper")
        val save = button("Save", children = listOf(wrapper))

        val choice = chooseMarks(window(save))

        assertEquals(listOf("Save"), choice.nodes.map { numbered -> numbered.node.name })
    }

    @Test
    fun `keeps an unnamed text field`() {
        val field = node("text", bounds = Bounds(0.0, 0.0, 200.0, 40.0))

        val choice = chooseMarks(window(field))

        assertEquals(listOf("text"), choice.nodes.map { numbered -> numbered.node.role })
    }

    @Test
    fun `stops at the limit and counts the rest`() {
        val buttons = (0 until 5).map { index -> button("Button $index", Bounds(0.0, index * 30.0, 80.0, 20.0)) }

        val choice = chooseMarks(window(*buttons.toTypedArray()), limit = 3)

        assertEquals(listOf("Button 0", "Button 1", "Button 2"), choice.nodes.map { numbered -> numbered.node.name })
        assertEquals(2, choice.unnumberedCount)
    }

    @Test
    fun `numbers from one`() {
        val choice = chooseMarks(window(button("A"), button("B", Bounds(0.0, 40.0, 80.0, 30.0))))

        assertEquals(listOf(1, 2), choice.nodes.map { numbered -> numbered.number })
    }

    @Test
    fun `keeps the full bounds in the marked element`() {
        val partly = node("label", name = "Line 5", bounds = Bounds(0.0, 90.0, 100.0, 20.0))
        val list = node("scroll pane", bounds = Bounds(0.0, 0.0, 100.0, 100.0)).copy(children = listOf(partly))

        val marks = chooseMarks(window(list)).toMarkSet(window = 0)

        assertEquals(
            Mark(2, MarkedElement("label", "Line 5", null, 0, Bounds(0.0, 90.0, 100.0, 20.0))),
            marks.marks.last(),
        )
    }

    private fun window(vararg children: UiNode): WindowTree =
        WindowTree(
            0,
            "Main",
            node("frame", name = "Main", bounds = Bounds(0.0, 0.0, 400.0, 300.0)).copy(children = children.toList()),
        )

    private fun button(
        name: String,
        bounds: Bounds = Bounds(0.0, 0.0, 80.0, 30.0),
        children: List<UiNode> = emptyList(),
    ): UiNode = node("push button", name = name, bounds = bounds).copy(children = children)

    private fun node(
        role: String,
        name: String? = null,
        bounds: Bounds = Bounds(0.0, 0.0, 80.0, 30.0),
    ): UiNode =
        UiNode(
            role = role,
            name = name,
            description = null,
            states = setOf(NodeState.ENABLED, NodeState.SHOWING),
            value = null,
            bounds = bounds,
            testTag = null,
            windowIndex = 0,
            children = emptyList(),
        )
}
