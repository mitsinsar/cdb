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

    @Test
    fun `round-trips the unchecked node state`() {
        val tapped = tappedWith(NodeState.UNCHECKED)

        val line = CommandResultCodec.encode(tapped)

        assertEquals(DecodeResult.Decoded(tapped), CommandResultCodec.decode(line))
        assertEquals(true, """"unchecked"""" in line)
    }

    @Test
    fun `round-trips the mixed node state`() {
        val tapped = tappedWith(NodeState.MIXED)

        val line = CommandResultCodec.encode(tapped)

        assertEquals(DecodeResult.Decoded(tapped), CommandResultCodec.decode(line))
        assertEquals(true, """"mixed"""" in line)
    }

    @Test
    fun `reads an unknown node state without failing`() {
        val line = CommandResultCodec.encode(tappedWith(NodeState.MIXED)).replace(""""mixed"""", """"sparkling"""")

        val result = CommandResultCodec.decode(line)

        val tapped = (result as DecodeResult.Decoded).value as CommandResult.Tapped
        assertEquals(setOf(NodeState.ENABLED), tapped.node?.states)
    }

    private fun tappedWith(state: NodeState): CommandResult.Tapped =
        CommandResult.Tapped(sampleNode().copy(states = setOf(NodeState.ENABLED, state)))
}
