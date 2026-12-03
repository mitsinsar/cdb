package com.mitsinsar.cdb.mcp.tools.cdb

data class AssertRequest(
    val app: String? = null,
    val window: String? = null,
    val text: String? = null,
    val tag: String? = null,
    val contains: Boolean = false,
    val index: Int? = null,
    val role: String? = null,
    val regex: Boolean = false,
    val isGone: Boolean = false,
    val check: CheckArguments = CheckArguments(),
    val mark: Int? = null,
)
