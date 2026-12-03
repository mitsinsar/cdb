package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.TapTarget

data class DragRequest(
    val from: PointerGestureRequest = PointerGestureRequest(),
    val to: String? = null,
    val toContains: Boolean = false,
    val toTag: String? = null,
    val toIndex: Int? = null,
    val toRole: String? = null,
    val toRegex: Boolean = false,
    val toAt: TapTarget.At? = null,
    val toMark: Int? = null,
    val steps: Int? = null,
    val durationMs: Long? = null,
    val via: List<TapTarget.At> = emptyList(),
)
