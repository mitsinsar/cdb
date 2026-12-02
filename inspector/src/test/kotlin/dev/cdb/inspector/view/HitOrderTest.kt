package dev.cdb.inspector.view

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HitOrderTest {
    private val someArea = Area(left = 0.0, top = 0.0, width = 10.0, height = 10.0)

    @Test
    fun `puts deeper rows first`() {
        val rows = listOf(rowOf(id = 0, depth = 0), rowOf(id = 1, depth = 1), rowOf(id = 2, depth = 2))

        assertEquals(listOf(2, 1, 0), hitOrderOf(rows))
    }

    @Test
    fun `puts later siblings first`() {
        val rows = listOf(rowOf(id = 0, depth = 0), rowOf(id = 1, depth = 1), rowOf(id = 2, depth = 1))

        assertEquals(listOf(2, 1, 0), hitOrderOf(rows))
    }

    @Test
    fun `leaves out rows that are not showing or have no area`() {
        val rows =
            listOf(
                rowOf(id = 0, depth = 0),
                rowOf(id = 1, depth = 1).copy(isShowing = false),
                rowOf(id = 2, depth = 1).copy(area = null),
            )

        assertEquals(listOf(0), hitOrderOf(rows))
    }

    private fun rowOf(
        id: Int,
        depth: Int,
    ): NodeRow =
        NodeRow(
            id = id,
            path = "",
            depth = depth,
            line = "row $id",
            isShowing = true,
            area = someArea,
            problem = null,
            properties = emptyList(),
        )
}
