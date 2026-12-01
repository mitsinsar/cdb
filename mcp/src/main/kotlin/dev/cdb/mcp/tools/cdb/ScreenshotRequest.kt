package dev.cdb.mcp.tools.cdb

data class ScreenshotRequest(
    val app: String? = null,
    val window: String? = null,
    val marks: Boolean = false,
)
