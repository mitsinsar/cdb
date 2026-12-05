package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

private const val FIRST_ROW_Y = 0.0
private const val SECOND_ROW_Y = 40.0
private const val ROW_HEIGHT = 20.0
private const val NODE_WIDTH = 20.0

class ToggleLabelTest {
    @Test
    fun `names an unnamed toggle after the label on its row`() {
        val toggle = toggleAt(FIRST_ROW_Y)
        val siblings = listOf(labelAt("Other row", SECOND_ROW_Y), toggle, labelAt("Remember me", FIRST_ROW_Y))

        assertEquals("Remember me", labelFor(toggle, siblings))
    }

    @Test
    fun `prefers the label after the toggle`() {
        val toggle = toggleAt(FIRST_ROW_Y)
        val siblings = listOf(labelAt("Before", FIRST_ROW_Y), toggle, labelAt("After", FIRST_ROW_Y))

        assertEquals("After", labelFor(toggle, siblings))
    }

    @Test
    fun `does not name a toggle across parents`() {
        val row = namedNode(name = null, children = listOf(toggleAt(FIRST_ROW_Y)), role = "panel")

        val labelled = withToggleLabels(listOf(read(row), read(labelAt("Remember me", FIRST_ROW_Y))))

        assertNull(
            labelled
                .first()
                .children
                .single()
                .name,
        )
    }

    @Test
    fun `keeps a toggle's own name`() {
        val toggle = toggleAt(FIRST_ROW_Y).copy(name = "Accept terms")
        val siblings = listOf(toggle, labelAt("Remember me", FIRST_ROW_Y))

        assertNull(labelFor(toggle, siblings))
    }

    @Test
    fun `gives two toggles on one row their own labels`() {
        val siblings =
            listOf(
                composeToggle(toggleAt(FIRST_ROW_Y)),
                read(labelAt("Bold", FIRST_ROW_Y)),
                composeToggle(toggleAt(FIRST_ROW_Y)),
                read(labelAt("Italic", FIRST_ROW_Y)),
            )

        val labelled = withToggleLabels(siblings)

        assertEquals(listOf("Bold", "Bold", "Italic", "Italic"), labelled.map { node -> node.name })
    }

    @Test
    fun `leaves a merged row's name alone and gives it the state`() {
        val states = setOf(NodeState.ENABLED) + toggleStatesOf(ToggleRead.ON, isSelected = null, "check box")
        val row = toggleAt(FIRST_ROW_Y).copy(name = "Remember me", states = states)

        val labelled = withToggleLabels(listOf(composeToggle(row), read(labelAt("Forgot password", FIRST_ROW_Y))))

        assertEquals(row, labelled.first())
    }

    @Test
    fun `does not name a checked swing check box after a label`() {
        val swingCheckBox = toggleAt(FIRST_ROW_Y).copy(states = setOf(NodeState.ENABLED, NodeState.CHECKED))

        val labelled = withToggleLabels(listOf(read(swingCheckBox), read(labelAt("Remember me", FIRST_ROW_Y))))

        assertNull(labelled.first().name)
    }

    private fun composeToggle(node: UiNode): ReadNode = ReadNode(node, hasComposeCheckState = true)

    private fun read(node: UiNode): ReadNode = ReadNode(node, hasComposeCheckState = false)

    private fun toggleAt(rowY: Double): UiNode =
        namedNode(name = null, role = "check box").copy(states = setOf(NodeState.UNCHECKED), bounds = rowBounds(rowY))

    private fun labelAt(
        name: String,
        rowY: Double,
    ): UiNode = namedNode(name, role = "label").copy(bounds = rowBounds(rowY))

    private fun rowBounds(rowY: Double): Bounds = Bounds(x = 0.0, y = rowY, width = NODE_WIDTH, height = ROW_HEIGHT)
}
