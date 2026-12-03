package com.mitsinsar.cdb.mcp.tools.cdb

data class LogsRequest(
    val app: String? = null,
    val level: String? = null,
    val grep: String? = null,
    val regex: Boolean = false,
    val uncaught: Boolean = false,
    val limit: Int? = null,
    val after: Long? = null,
)
