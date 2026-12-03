package com.mitsinsar.cdb.mcp.tools.cdb

data class ScreenshotRequest(
    val app: String? = null,
    val window: String? = null,
    val marks: Boolean = false,
    val text: String? = null,
    val tag: String? = null,
    val contains: Boolean = false,
    val index: Int? = null,
    val role: String? = null,
    val regex: Boolean = false,
    val mark: Int? = null,
    val allWindows: Boolean = false,
    val output: String? = null,
    val compare: CompareArguments = CompareArguments(),
)
