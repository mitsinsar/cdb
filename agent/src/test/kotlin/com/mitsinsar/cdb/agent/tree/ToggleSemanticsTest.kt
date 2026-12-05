package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ToggleSemanticsTest {
    @Test
    fun `maps a checkbox role to check box`() {
        assertEquals("check box", toggleRoleOf("Checkbox", isToggleable = true))
    }

    @Test
    fun `maps a switch role to switch`() {
        assertEquals("switch", toggleRoleOf("Switch", isToggleable = true))
    }

    @Test
    fun `treats a toggleable node without a role as a check box`() {
        assertEquals("check box", toggleRoleOf(null, isToggleable = true))
    }

    @Test
    fun `maps on, off and indeterminate to checked, unchecked and mixed`() {
        val states = ToggleRead.entries.map { toggle -> toggleStatesOf(toggle, isSelected = null, "check box") }

        assertEquals(listOf(setOf(NodeState.CHECKED), setOf(NodeState.UNCHECKED), setOf(NodeState.MIXED)), states)
    }

    @Test
    fun `maps a selected radio button to checked`() {
        assertEquals(setOf(NodeState.CHECKED), toggleStatesOf(null, isSelected = true, "radio button"))
    }

    @Test
    fun `keeps a specific accessibility role over the compose role`() {
        val semantics = toggleRead(ToggleRead.ON, roleName = "Checkbox")

        assertEquals("toggle button", nodeRoleNameOf("toggle button", semantics))
    }

    @Test
    fun `reports a compose switch that accessibility calls a check box as a switch`() {
        val semantics = toggleRead(ToggleRead.ON, roleName = "Switch")

        assertEquals("switch", nodeRoleNameOf("check box", semantics))
    }

    @Test
    fun `gives an unknown compose node its toggle role`() {
        val semantics = toggleRead(ToggleRead.ON, roleName = "Switch")

        assertEquals("switch", nodeRoleNameOf("unknown", semantics))
    }

    @Test
    fun `replaces the accessibility check state with the compose one`() {
        val states = withCheckStates(setOf(NodeState.ENABLED, NodeState.CHECKED), setOf(NodeState.MIXED))

        assertEquals(setOf(NodeState.ENABLED, NodeState.MIXED), states)
    }

    @Test
    fun `checks a selected compose radio button that accessibility reports as a label`() {
        val states = composeCheckStatesOf(selectedRadioButton())

        assertEquals(setOf(NodeState.CHECKED), states)
    }

    private fun selectedRadioButton(): NodeSemantics.Read =
        NodeSemantics.Read(
            contentDescriptions = null,
            texts = listOf("Small"),
            testTag = null,
            layerKind = null,
            toggleState = null,
            isSelected = true,
            roleName = "RadioButton",
        )

    private fun toggleRead(
        toggle: ToggleRead,
        roleName: String,
    ): NodeSemantics.Read =
        NodeSemantics.Read(
            contentDescriptions = null,
            texts = null,
            testTag = null,
            layerKind = null,
            toggleState = toggle,
            isSelected = null,
            roleName = roleName,
        )
}
