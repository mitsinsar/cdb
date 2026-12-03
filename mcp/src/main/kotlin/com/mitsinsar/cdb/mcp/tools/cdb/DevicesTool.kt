package com.mitsinsar.cdb.mcp.tools.cdb

private const val APPS_FIELD = "apps"

private val devicesSchema = ToolSchema(ToolName.DEVICES, properties = emptyList())

internal fun devicesTool(tools: CdbTools): CdbTool<Unit> =
    CdbTool(
        devicesSchema,
        { arguments -> arguments.requestOf(Unit) },
        { _ -> tools.devices().withJsonUnder(APPS_FIELD) },
    )
