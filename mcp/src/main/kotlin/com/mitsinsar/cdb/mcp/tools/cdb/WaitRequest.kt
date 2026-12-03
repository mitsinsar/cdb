package com.mitsinsar.cdb.mcp.tools.cdb

data class WaitRequest(
    val app: String? = null,
    val window: String? = null,
    val text: String? = null,
    val tag: String? = null,
    val contains: Boolean = false,
    val index: Int? = null,
    val role: String? = null,
    val regex: Boolean = false,
    val gone: Boolean = false,
    val changes: Boolean = false,
    val idle: Boolean = false,
    val check: CheckArguments = CheckArguments(),
    val timeoutMs: Long? = null,
    val pollMs: Long? = null,
    val quietForMs: Long? = null,
    val mark: Int? = null,
)
