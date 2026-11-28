package dev.cdb.agent.tree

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
    fun `cannot read tags before a compose node is seen`() {
        val tagReader = ComposeTestTags()

        tagReader.readTag(FakeAccessible { emptyList() })

        assertFalse(tagReader.canReadTags)
    }
}
