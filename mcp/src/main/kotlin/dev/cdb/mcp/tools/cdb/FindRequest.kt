package dev.cdb.mcp.tools.cdb

data class FindRequest(
    val app: String? = null,
    val window: String? = null,
    val text: String? = null,
    val tag: String? = null,
    val contains: Boolean = false,
    val index: Int? = null,
    val role: String? = null,
    val regex: Boolean = false,
    val valuesOnly: Boolean = false,
)
