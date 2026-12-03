package com.mitsinsar.cdb.mcp.tools.cdb

data class DumpRequest(
    val app: String? = null,
    val window: String? = null,
    val filter: String? = null,
    val maxDepth: Int? = null,
)
