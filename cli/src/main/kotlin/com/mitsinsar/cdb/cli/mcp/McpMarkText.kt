package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.text.countText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName

private const val MCP_MARK_SOURCE = "from the last screenshot taken with ${ParameterName.MARKS}"

internal object McpMarkText {
    const val MARKS_HELP =
        "Draw a numbered box around each element and list them, so a number can be passed as " +
            "${ParameterName.MARK} to the input tools until the next numbered screenshot."

    fun numberedLead(count: Int): String {
        val elements = elementsText(count)
        return "Numbered $elements; pass a number as ${ParameterName.MARK} to tap, type and the other input tools."
    }

    fun markParameterHelp(action: String): String = "Number of the element to $action, $MCP_MARK_SOURCE."

    private fun elementsText(count: Int): String = countText(count, "element", "elements")
}
