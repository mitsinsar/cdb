package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.request.TapTarget

data class ScrollRequest(
    val app: String? = null,
    val window: String? = null,
    val direction: ScrollDirection? = null,
    val inText: String? = null,
    val inContains: Boolean = false,
    val inTag: String? = null,
    val inIndex: Int? = null,
    val inRole: String? = null,
    val inRegex: Boolean = false,
    val inMark: Int? = null,
    val at: TapTarget.At? = null,
    val steps: Int? = null,
    val until: String? = null,
    val untilTag: String? = null,
    val contains: Boolean = false,
    val role: String? = null,
    val regex: Boolean = false,
    val to: String? = null,
    val toTag: String? = null,
    val toIndex: Int? = null,
    val toMark: Int? = null,
    val maxSteps: Int? = null,
    val timeoutMs: Long? = null,
    val waitMs: Long? = null,
)
