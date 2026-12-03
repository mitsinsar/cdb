package com.mitsinsar.cdb.mcp.tools.cdb

private val infoSchema = ToolSchema(ToolName.INFO, listOf(appProperty, booleanProperty(ParameterName.THREADS)))

internal fun infoTool(tools: CdbTools): CdbTool<InfoRequest> = CdbTool(infoSchema, ::readInfoRequest, tools::info)

private fun readInfoRequest(arguments: ToolArguments): ArgumentRead<InfoRequest> =
    arguments.requestOf(InfoRequest(arguments.app(), arguments.flag(ParameterName.THREADS)))
