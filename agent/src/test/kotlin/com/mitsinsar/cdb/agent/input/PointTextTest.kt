package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PointTextTest {
    @Test
    fun `writes whole coordinates without a fraction`() {
        assertEquals("5000,20", pointText(Point(5000.0, 20.0)))
    }

    @Test
    fun `keeps the fraction of a coordinate that has one`() {
        assertEquals("60.25,40", pointText(Point(60.25, 40.0)))
    }

    @Test
    fun `says which point is outside which window`() {
        val message = outsideWindowMessage("The via point", Point(950.0, 20.0), "cdb sample")

        assertEquals("The via point 950,20 is outside the window \"cdb sample\"", message)
    }
}
