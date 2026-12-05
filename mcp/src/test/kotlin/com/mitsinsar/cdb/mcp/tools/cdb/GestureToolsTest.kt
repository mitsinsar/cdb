package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class GestureToolsTest {
    private val tools = FakeCdbTools()

    @ParameterizedTest
    @ValueSource(strings = ["double-tap", "right-click", "hover"])
    fun `reads a pointer gesture the way tap is read`(tool: String) {
        tools.call(tool, """{"app":"Notes","window":1,"text":"OK","contains":true,"index":2}""")

        val expected = PointerGestureRequest(app = "Notes", window = "1", text = "OK", contains = true, index = 2)
        assertEquals(listOf(expected), tools.requests)
    }

    @ParameterizedTest
    @ValueSource(strings = ["double-tap", "right-click", "hover"])
    fun `reads role and regex for a pointer gesture`(tool: String) {
        tools.call(tool, """{"text":"^Row","role":"list item","regex":true}""")

        val expected = PointerGestureRequest(text = "^Row", role = "list item", regex = true)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads role and regex for a long press`() {
        tools.call("long-press", """{"text":"^Photo","role":"image","regex":true}""")

        val expected = LongPressRequest(PointerGestureRequest(text = "^Photo", role = "image", regex = true))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads at as a point for a pointer gesture`() {
        tools.call("hover", """{"at":{"x":12.5,"y":40}}""")

        assertEquals(listOf(PointerGestureRequest(at = TapTarget.At(12.5, 40.0))), tools.requests)
    }

    @Test
    fun `reads how long a long press holds`() {
        tools.call("long-press", """{"text":"Photo","holdMs":2000}""")

        val expected = LongPressRequest(PointerGestureRequest(text = "Photo"), holdMs = 2_000)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `rejects a hold shorter than a long press`() {
        val outcome = tools.call("long-press", """{"text":"Photo","holdMs":100}""")

        assertEquals("\"holdMs\" must be an integer from 600 to 30000.", invalidMessageOf(outcome))
    }

    @Test
    fun `reads a scroll until call`() {
        tools.call("scroll", """{"direction":"down","until":"Row 40","inTag":"rows","timeoutMs":4000}""")

        val expected =
            ScrollRequest(direction = ScrollDirection.DOWN, until = "Row 40", inTag = "rows", timeoutMs = 4_000)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a scroll by steps inside a container`() {
        tools.call("scroll", """{"in":"List","inContains":true,"inIndex":1,"steps":5}""")

        val expected = ScrollRequest(inText = "List", inContains = true, inIndex = 1, steps = 5)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads role and regex for the element a scroll waits for and its container`() {
        tools.call("scroll", """{"until":"^Item","role":"label","regex":true,"inRole":"list","inRegex":true}""")

        val expected =
            ScrollRequest(until = "^Item", role = "label", regex = true, inRole = "list", inRegex = true)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `rejects a direction that is not one of the four`() {
        val outcome = tools.call("scroll", """{"direction":"sideways"}""")

        assertEquals("\"direction\" must be one of up, down, left, right.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects more scroll steps than the agent takes`() {
        val outcome = tools.call("scroll", """{"steps":101}""")

        assertEquals("\"steps\" must be an integer from 1 to 100.", invalidMessageOf(outcome))
    }

    @Test
    fun `reads a drag between two elements`() {
        tools.call("drag", """{"text":"Card A","to":"Done","toContains":true,"toIndex":0,"steps":4,"durationMs":500}""")

        val expected =
            DragRequest(
                from = PointerGestureRequest(text = "Card A"),
                to = "Done",
                toContains = true,
                toIndex = 0,
                steps = 4,
                durationMs = 500,
            )
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads role and regex for both ends of a drag`() {
        tools.call(
            "drag",
            """{"text":"^Card","role":"image","regex":true,"to":"^Done","toRole":"list","toRegex":true}""",
        )

        val expected =
            DragRequest(
                from = PointerGestureRequest(text = "^Card", role = "image", regex = true),
                to = "^Done",
                toRole = "list",
                toRegex = true,
            )
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads the end of a drag given as a point`() {
        tools.call("drag", """{"at":{"x":1,"y":2},"toAt":{"x":30,"y":40}}""")

        val expected =
            DragRequest(from = PointerGestureRequest(at = TapTarget.At(1.0, 2.0)), toAt = TapTarget.At(30.0, 40.0))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a to mark`() {
        tools.call("drag", """{"mark":3,"toMark":7}""")

        assertEquals(listOf(DragRequest(from = PointerGestureRequest(mark = 3), toMark = 7)), tools.requests)
    }

    @Test
    fun `reads an in mark`() {
        tools.call("scroll", """{"inMark":4}""")

        assertEquals(listOf(ScrollRequest(inMark = 4)), tools.requests)
    }

    @Test
    fun `reads at as a point for a scroll`() {
        tools.call("scroll", """{"at":{"x":12.5,"y":40}}""")

        assertEquals(listOf(ScrollRequest(at = TapTarget.At(12.5, 40.0))), tools.requests)
    }

    @Test
    fun `reads a mark for a long press`() {
        tools.call("long-press", """{"mark":5}""")

        assertEquals(listOf(LongPressRequest(PointerGestureRequest(mark = 5))), tools.requests)
    }

    @Test
    fun `rejects a drag that lasts longer than the agent allows`() {
        val outcome = tools.call("drag", """{"text":"A","to":"B","durationMs":30001}""")

        assertEquals("\"durationMs\" must be an integer from 0 to 30000.", invalidMessageOf(outcome))
    }

    @Test
    fun `passes via points to drag`() {
        tools.call("drag", """{"text":"A","toAt":{"x":9,"y":9},"via":[{"x":1,"y":2},{"x":3.5,"y":4}]}""")

        val via = listOf(TapTarget.At(1.0, 2.0), TapTarget.At(3.5, 4.0))
        val expected = DragRequest(PointerGestureRequest(text = "A"), toAt = TapTarget.At(9.0, 9.0), via = via)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `refuses a via point that is not a point`() {
        val outcome = tools.call("drag", """{"text":"A","toAt":{"x":9,"y":9},"via":[{"x":1}]}""")

        assertEquals("\"via\" must be an array of objects with numbers x and y.", invalidMessageOf(outcome))
    }

    @Test
    fun `reads how long to wait for the element of a scroll`() {
        tools.call("scroll", """{"direction":"down","in":"List","waitMs":1500}""")

        val expected = ScrollRequest(direction = ScrollDirection.DOWN, inText = "List", waitMs = 1_500)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads how long to wait for the start of a drag`() {
        tools.call("drag", """{"text":"Card","toTag":"done","waitMs":2500}""")

        val expected = DragRequest(PointerGestureRequest(text = "Card", waitMs = 2_500), toTag = "done")
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads a scroll to call`() {
        tools.call("scroll", """{"to":"Save","contains":true,"role":"push button","toIndex":1,"maxSteps":9}""")

        val expected = ScrollRequest(to = "Save", contains = true, role = "push button", toIndex = 1, maxSteps = 9)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads the tag and the mark of the element a scroll goes to`() {
        tools.call("scroll", """{"toTag":"save"}""")
        tools.call("scroll", """{"toMark":6,"waitMs":500}""")

        val expected = listOf(ScrollRequest(toTag = "save"), ScrollRequest(toMark = 6, waitMs = 500))
        assertEquals(expected, tools.requests)
    }
}
