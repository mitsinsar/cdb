package com.mitsinsar.cdb.cli.gesture

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DragPathStepsTest {
    @Test
    fun `accepts as many steps as segments`() {
        val problem = dragPathProblem(DragPathCount(steps = 3, viaCount = 2), DRAG_PATH_FLAGS)

        assertNull(problem)
    }

    @Test
    fun `refuses fewer steps than segments`() {
        val problem = dragPathProblem(DragPathCount(steps = 2, viaCount = 2), DRAG_PATH_FLAGS)

        assertEquals("--steps 2 is fewer than the 3 segments of the path; give at least 3.", problem)
    }

    @Test
    fun `refuses more via points than a path takes`() {
        val problem = dragPathProblem(DragPathCount(steps = 50, viaCount = 21), DRAG_PATH_FLAGS)

        assertEquals("--via gives 21 points; a path takes at most 20.", problem)
    }
}
