package com.mitsinsar.cdb.protocol.tree

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NodeLayerTest {
    @Test
    fun `gives an element outside any layer the window content's index`() {
        assertEquals(WINDOW_CONTENT_LAYER, layerIndexOf(sampleNode()))
    }

    @Test
    fun `gives an element its layer's index`() {
        val node = sampleNode().copy(layer = NodeLayer(2, LayerKind.DIALOG))

        assertEquals(2, layerIndexOf(node))
    }
}
