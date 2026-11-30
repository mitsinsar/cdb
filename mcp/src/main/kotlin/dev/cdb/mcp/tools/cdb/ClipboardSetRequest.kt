package dev.cdb.mcp.tools.cdb

data class ClipboardSetRequest(
    val app: String? = null,
    val text: String,
)
