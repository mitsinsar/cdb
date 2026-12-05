package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.TapTarget

data class PointerGestureRequest(
    val app: String? = null,
    val window: String? = null,
    val text: String? = null,
    val tag: String? = null,
    val at: TapTarget.At? = null,
    val contains: Boolean = false,
    val index: Int? = null,
    val role: String? = null,
    val regex: Boolean = false,
    val mark: Int? = null,
    val waitMs: Long? = null,
    val noScroll: Boolean = false,
)
