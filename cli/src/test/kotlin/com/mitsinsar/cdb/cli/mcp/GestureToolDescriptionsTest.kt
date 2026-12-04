package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GestureToolDescriptionsTest {
    @Test
    fun `names the contains parameter when describing the text of a tap`() {
        val description = describeTool(ToolName.TAP).parameters.getValue(ParameterName.TEXT)

        assertEquals("Text of the element to tap: an exact match on its name, unless contains is given.", description)
    }

    @Test
    fun `names the contains parameter when describing the element a type taps first`() {
        val description = describeTool(ToolName.TYPE).parameters.getValue(ParameterName.INTO)

        val expected =
            "Text of the element to tap before typing: an exact match on its name, unless contains is given."
        assertEquals(expected, description)
    }

    @Test
    fun `names the contains parameter when describing the element a key taps first`() {
        val description = describeTool(ToolName.KEY).parameters.getValue(ParameterName.ON)

        val expected =
            "Text of the element to tap before pressing: an exact match on its name, unless contains is given."
        assertEquals(expected, description)
    }

    @Test
    fun `names the mcp parameters when describing the element a wait watches`() {
        val parameters = describeTool(ToolName.WAIT).parameters

        val expected =
            "Which match to wait for, or to watch with changes, when several match, counting from 0. Not with gone."
        assertEquals(expected, parameters.getValue(ParameterName.INDEX))
        assertEquals(
            "Text of the element to wait for: an exact match on its name, unless contains is given.",
            parameters.getValue(ParameterName.TEXT),
        )
    }

    @Test
    fun `names the contains parameter when describing the text of a gesture`() {
        val description = describeTool(ToolName.HOVER).parameters.getValue(ParameterName.TEXT)

        assertEquals("Text of the element to hover: an exact match on its name, unless contains is given.", description)
    }

    @Test
    fun `names the in contains parameter when describing the container of a scroll`() {
        val description = describeTool(ToolName.SCROLL).parameters.getValue(ParameterName.IN)

        val expected =
            "Text of the element to scroll inside: an exact match on its name, unless inContains is given. " +
                "The window by default."
        assertEquals(expected, description)
    }

    @Test
    fun `names the contains parameter when describing the element a scroll waits for`() {
        val description = describeTool(ToolName.SCROLL).parameters.getValue(ParameterName.UNTIL)

        val expected =
            "Scroll until the element with this text shows: an exact match on its name, unless contains is given."
        assertEquals(expected, description)
    }

    @Test
    fun `names the until parameter when describing the most steps of a scroll`() {
        val description = describeTool(ToolName.SCROLL).parameters.getValue(ParameterName.MAX_STEPS)

        assertEquals("Most wheel steps to take with until, from 1 to 500. Default: 50.", description)
    }

    @Test
    fun `names the until parameter when describing the timeout of a scroll`() {
        val description = describeTool(ToolName.SCROLL).parameters.getValue(ParameterName.TIMEOUT_MS)

        assertEquals("Give up until after this long, in milliseconds. Default: 10s.", description)
    }

    @Test
    fun `names the to contains parameter when describing the end of a drag`() {
        val description = describeTool(ToolName.DRAG).parameters.getValue(ParameterName.TO)

        val expected = "Text of the element to drag to: an exact match on its name, unless toContains is given."
        assertEquals(expected, description)
    }

    @Test
    fun `names the target parameters a wait needs when the tool may have no target`() {
        val tools = listOf(ToolName.TYPE, ToolName.PASTE, ToolName.KEY, ToolName.SCROLL)

        val clauses =
            tools.associateWith { tool ->
                describeTool(tool).parameters.getValue(ParameterName.WAIT_MS).substringAfter("fails at once. ")
            }

        val expected =
            mapOf(
                ToolName.TYPE to "A value above 0 needs a target: into, intoTag or intoMark.",
                ToolName.PASTE to "A value above 0 needs a target: into, intoTag or intoMark.",
                ToolName.KEY to "A value above 0 needs a target: on, onTag or onMark.",
                ToolName.SCROLL to "A value above 0 needs a target: in, inTag or inMark.",
            )
        assertEquals(expected, clauses)
    }
}
