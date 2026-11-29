package dev.cdb.mcp.tools

import dev.cdb.protocol.request.TapTarget

data class TapRequest(
    val app: String? = null,
    val window: String? = null,
    val text: String? = null,
    val tag: String? = null,
    val at: TapTarget.At? = null,
    val contains: Boolean = false,
    val index: Int? = null,
)
