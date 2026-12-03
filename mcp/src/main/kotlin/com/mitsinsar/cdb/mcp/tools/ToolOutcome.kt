package com.mitsinsar.cdb.mcp.tools

import com.mitsinsar.cdb.protocol.json.JsonValue

sealed interface ToolOutcome {
    data class Result(
        val content: List<ToolContent>,
        val structured: JsonValue?,
        val isError: Boolean,
    ) : ToolOutcome

    data class InvalidArguments(
        val message: String,
    ) : ToolOutcome
}
