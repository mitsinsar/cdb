package com.mitsinsar.cdb.mcp.tools.cdb

enum class RecordAction(
    val wireName: String,
) {
    START("start"),
    STOP("stop"),
}

data class RecordRequest(
    val action: RecordAction,
    val app: String? = null,
    val window: String? = null,
    val output: String? = null,
    val frames: String? = null,
    val fps: Int? = null,
    val timeoutMs: Long? = null,
)
