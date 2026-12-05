package com.mitsinsar.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TreeRolesTest {
    @Test
    fun `treats a push button as actionable in any case`() {
        assertTrue(isActionableRole("Push Button"))
    }

    @Test
    fun `treats a switch as actionable`() {
        assertTrue(isActionableRole("switch"))
    }

    @Test
    fun `does not treat a label as actionable`() {
        assertFalse(isActionableRole("label"))
    }

    @Test
    fun `treats a root pane as window level`() {
        assertTrue(isWindowLevelRole("root pane"))
    }

    @Test
    fun `recognises a scroll pane`() {
        assertTrue(isScrollPaneRole(SCROLL_PANE_ROLE))
    }
}
