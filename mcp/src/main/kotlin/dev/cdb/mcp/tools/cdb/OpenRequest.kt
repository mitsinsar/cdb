package dev.cdb.mcp.tools.cdb

data class OpenRequest(
    val app: String? = null,
    val route: String? = null,
    val parameters: Map<String, String> = emptyMap(),
    val link: String? = null,
)
