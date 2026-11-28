package dev.cdb.agent.tree

import androidx.compose.ui.platform.a11y.ComposeAccessible
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ComposeTestTagsTest {
    @Test
    fun `reads no tag when the node is not from compose`() {
        val tagReader = ComposeTestTags()

        val tag = tagReader.readTag(FakeAccessible { emptyList() })

        assertNull(tag)
    }

    @Test
    fun `reads no tag and reports tags unavailable when the compose api has changed`() {
        val tagReader = ComposeTestTags()

        val tag = tagReader.readTag(ComposeAccessible())

        assertNull(tag)
        assertFalse(tagReader.canReadTags)
    }
}
