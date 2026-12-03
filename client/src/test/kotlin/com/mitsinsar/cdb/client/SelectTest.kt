package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SelectTest {
    @Test
    fun `selects by exact text`() {
        assertEquals(TapTarget.ByText("Save", TextMatch.EXACT, index = null), Select.text("Save"))
    }

    @Test
    fun `selects by text contained`() {
        assertEquals(TapTarget.ByText("Sav", TextMatch.CONTAINS, index = null), Select.textContaining("Sav"))
    }

    @Test
    fun `selects by test tag`() {
        assertEquals(TapTarget.ByTag("save-button", index = null), Select.tag("save-button"))
    }

    @Test
    fun `selects by role`() {
        assertEquals(TapTarget.ByRole("Button", index = null), Select.role("Button"))
    }
}
