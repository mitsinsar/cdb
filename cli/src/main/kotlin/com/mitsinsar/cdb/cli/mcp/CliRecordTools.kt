package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.mcp.tools.cdb.RecordRequest
import com.mitsinsar.cdb.mcp.tools.cdb.RecordTools
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class CliRecordTools(
    private val recorder: McpRecorder,
) : RecordTools {
    override fun record(request: RecordRequest): ToolAnswer = recordAnswer(request, recorder)
}
