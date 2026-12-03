package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.record.RECORD_DEFAULT_FPS
import com.mitsinsar.cdb.cli.record.RECORD_DEFAULT_TIMEOUT_MS
import com.mitsinsar.cdb.cli.record.RECORD_MAX_FPS
import com.mitsinsar.cdb.cli.record.RECORD_MAX_TIMEOUT_MS
import com.mitsinsar.cdb.cli.record.RecordText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolTexts

internal val recordTexts =
    ToolTexts(
        McpRecordText.HELP,
        mapOf(
            ParameterName.ACTION to McpRecordText.ACTION_HELP,
            ParameterName.APP to McpRecordText.startOnlyHelp(CliText.APP_OPTION_HELP),
            ParameterName.WINDOW to McpRecordText.startOnlyHelp(RecordText.WINDOW_HELP),
            ParameterName.OUTPUT to McpRecordText.startOnlyHelp(RecordText.OUTPUT_HELP),
            ParameterName.FRAMES to McpRecordText.startOnlyHelp(RecordText.FRAMES_HELP),
            ParameterName.FPS to McpRecordText.startOnlyHelp(RecordText.fpsHelp(RECORD_DEFAULT_FPS, RECORD_MAX_FPS)),
            ParameterName.TIMEOUT_MS to
                McpRecordText.startOnlyHelp(
                    McpRecordText.timeoutHelp(RECORD_DEFAULT_TIMEOUT_MS, RECORD_MAX_TIMEOUT_MS),
                ),
        ),
    )
