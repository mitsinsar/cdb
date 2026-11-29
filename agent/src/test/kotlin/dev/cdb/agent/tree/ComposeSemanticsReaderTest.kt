package dev.cdb.agent.tree

import androidx.compose.ui.platform.a11y.ComposeAccessible
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import androidx.compose.ui.platform.ComposeAccessible as OldPackageComposeAccessible

class ComposeSemanticsReaderTest {
    @Test
    fun `reads a node that is not from compose as not compose`() {
        val reader = ComposeSemanticsReader()

        val semantics = reader.read(FakeAccessible { emptyList() })

        assertEquals(NodeSemantics.NotCompose, semantics)
    }

    @Test
    fun `reads a compose node as unreadable when the compose api has changed`() {
        val reader = ComposeSemanticsReader()

        val semantics = reader.read(ComposeAccessible())

        assertEquals(NodeSemantics.Unreadable, semantics)
    }

    @Test
    fun `reports semantics unavailable when the compose api has changed`() {
        val reader = ComposeSemanticsReader()

        reader.read(ComposeAccessible())

        assertFalse(reader.canReadSemantics)
    }

    @Test
    fun `reads a node from compose's old package as unreadable when the compose api has changed`() {
        val reader = ComposeSemanticsReader()

        val semantics = reader.read(OldPackageComposeAccessible())

        assertEquals(NodeSemantics.Unreadable, semantics)
    }
}
