package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.KeyPress

data class RequestedKey(
    val spec: String,
    val keyPress: KeyPress,
)

data class KeyRequest(
    val app: String? = null,
    val window: String? = null,
    val keys: List<RequestedKey>,
    val on: String? = null,
    val onTag: String? = null,
    val contains: Boolean = false,
    val index: Int? = null,
    val role: String? = null,
    val regex: Boolean = false,
    val onMark: Int? = null,
    val waitMs: Long? = null,
    val noScroll: Boolean = false,
)
