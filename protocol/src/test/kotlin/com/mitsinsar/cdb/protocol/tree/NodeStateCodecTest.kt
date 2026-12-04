package com.mitsinsar.cdb.protocol.tree

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NodeStateCodecTest {
    @Test
    fun `round-trips the in menu bar node state`() {
        val node = sampleNode().copy(states = setOf(NodeState.ENABLED, NodeState.IN_MENU_BAR))
        val tapped = CommandResult.Tapped(node)

        val line = CommandResultCodec.encode(tapped)

        assertEquals(DecodeResult.Decoded(tapped), CommandResultCodec.decode(line))
        assertEquals(true, """"in_menu_bar"""" in line)
    }
}
