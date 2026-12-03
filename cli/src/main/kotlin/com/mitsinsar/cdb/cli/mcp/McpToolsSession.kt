package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.mcp.tools.cdb.CdbTools

internal data class McpToolsSession(
    val tools: CdbTools,
    val recorder: AutoCloseable,
)
