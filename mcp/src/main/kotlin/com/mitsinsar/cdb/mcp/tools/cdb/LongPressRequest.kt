package com.mitsinsar.cdb.mcp.tools.cdb

data class LongPressRequest(
    val target: PointerGestureRequest = PointerGestureRequest(),
    val holdMs: Long? = null,
)
