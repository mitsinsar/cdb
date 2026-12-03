package com.mitsinsar.cdb.mcp.tools.cdb

private val stateSchema = ToolSchema(ToolName.STATE, listOf(appProperty, stringProperty(ParameterName.NAME)))

internal fun stateTool(tools: CdbTools): CdbTool<StateRequest> = CdbTool(stateSchema, ::readStateRequest, tools::state)

private fun readStateRequest(arguments: ToolArguments): ArgumentRead<StateRequest> =
    arguments.requestOf(StateRequest(arguments.app(), arguments.nonEmptyString(ParameterName.NAME)))
