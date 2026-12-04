package com.mitsinsar.cdb.mcp.tools.cdb

data class DialogChooseRequest(
    val app: String? = null,
    val window: String? = null,
    val paths: List<String>,
)
