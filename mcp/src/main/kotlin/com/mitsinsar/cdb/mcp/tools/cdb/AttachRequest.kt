package com.mitsinsar.cdb.mcp.tools.cdb

data class AttachRequest(
    val app: String,
    val name: String? = null,
    val timeoutMs: Long? = null,
)
