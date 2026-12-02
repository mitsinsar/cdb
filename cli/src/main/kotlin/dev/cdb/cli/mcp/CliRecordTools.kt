package dev.cdb.cli.mcp

import dev.cdb.mcp.tools.cdb.RecordRequest
import dev.cdb.mcp.tools.cdb.RecordTools
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal class CliRecordTools(
    private val recorder: McpRecorder,
) : RecordTools {
    override fun record(request: RecordRequest): ToolAnswer = recordAnswer(request, recorder)
}
