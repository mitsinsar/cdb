package com.mitsinsar.cdb.mcp.tools.cdb

data class PasteRequest(
    val app: String? = null,
    val window: String? = null,
    val text: String,
    val into: String? = null,
    val intoTag: String? = null,
    val contains: Boolean = false,
    val index: Int? = null,
    val role: String? = null,
    val regex: Boolean = false,
    val intoMark: Int? = null,
    val noRestore: Boolean = false,
    val waitMs: Long? = null,
    val noScroll: Boolean = false,
)
