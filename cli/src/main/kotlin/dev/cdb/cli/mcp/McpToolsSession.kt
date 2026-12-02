package dev.cdb.cli.mcp

import dev.cdb.mcp.tools.cdb.CdbTools

internal data class McpToolsSession(
    val tools: CdbTools,
    val recorder: AutoCloseable,
)
