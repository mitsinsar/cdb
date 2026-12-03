package com.mitsinsar.cdb.mcp.tools.cdb

private val quitSchema = ToolSchema(ToolName.QUIT, listOf(appProperty, durationProperty(ParameterName.TIMEOUT_MS)))

internal fun quitTool(tools: CdbTools): CdbTool<QuitRequest> = CdbTool(quitSchema, ::readQuitRequest, tools::quit)

private fun readQuitRequest(arguments: ToolArguments): ArgumentRead<QuitRequest> =
    arguments.requestOf(QuitRequest(arguments.app(), arguments.duration(ParameterName.TIMEOUT_MS)))
