package com.mitsinsar.cdb.mcp.tools.cdb

data class RestartRequest(
    val app: String? = null,
    val env: Map<String, String> = emptyMap(),
    val stopTimeoutMs: Long? = null,
    val timeoutMs: Long? = null,
    val locale: String? = null,
    val timeZone: String? = null,
    val scale: ScaleSetting? = null,
)
