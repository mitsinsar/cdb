package dev.cdb.mcp.tools.cdb

import dev.cdb.protocol.request.ScrollDirection

data class ScrollRequest(
    val app: String? = null,
    val window: String? = null,
    val direction: ScrollDirection? = null,
    val inText: String? = null,
    val inContains: Boolean = false,
    val inTag: String? = null,
    val inIndex: Int? = null,
    val steps: Int? = null,
    val until: String? = null,
    val untilTag: String? = null,
    val contains: Boolean = false,
    val maxSteps: Int? = null,
    val timeoutMs: Long? = null,
)
