package dev.cdb.mcp.tools

data class KillRequest(
    val app: String? = null,
    val all: Boolean = false,
    val timeoutMs: Long? = null,
    val force: Boolean = false,
    val noForce: Boolean = false,
)
