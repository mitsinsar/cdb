package com.mitsinsar.cdb.mcp.tools.cdb

data class QuitRequest(
    val app: String? = null,
    val timeoutMs: Long? = null,
    val force: Boolean = false,
)
