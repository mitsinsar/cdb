package dev.cdb.mcp.tools.cdb

data class InfoRequest(
    val app: String? = null,
    val threads: Boolean = false,
)
