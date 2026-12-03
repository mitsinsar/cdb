package dev.cdb.cli.marks

import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.LayerArea
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val menuArea = Bounds(300.0, 0.0, 80.0, 70.0)

class LayerCoverTest {
    @Test
    fun `finds a box wholly inside a higher layer covered`() {
        val box = Bounds(310.0, 10.0, 40.0, 20.0)

        assertTrue(isCovered(box, ownLayer = 0, areas = listOf(LayerArea(1, menuArea))))
    }

    @Test
    fun `finds a box partly outside the layer uncovered`() {
        val box = Bounds(250.0, 10.0, 100.0, 20.0)

        assertFalse(isCovered(box, ownLayer = 0, areas = listOf(LayerArea(1, menuArea))))
    }

    @Test
    fun `finds nothing covered by its own layer or one below`() {
        val box = Bounds(310.0, 10.0, 40.0, 20.0)
        val areas = listOf(LayerArea(1, menuArea), LayerArea(2, menuArea))

        assertFalse(isCovered(box, ownLayer = 2, areas = areas))
    }
}
