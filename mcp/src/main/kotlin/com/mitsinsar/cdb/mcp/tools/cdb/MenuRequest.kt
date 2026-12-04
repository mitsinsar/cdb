package com.mitsinsar.cdb.mcp.tools.cdb

data class MenuRequest(
    val app: String? = null,
    val window: String? = null,
    val path: List<String> = emptyList(),
)
