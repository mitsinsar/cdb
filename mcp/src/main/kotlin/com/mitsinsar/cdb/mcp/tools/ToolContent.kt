package com.mitsinsar.cdb.mcp.tools

sealed interface ToolContent {
    data class Text(
        val text: String,
    ) : ToolContent

    data class Image(
        val base64Png: String,
    ) : ToolContent
}
