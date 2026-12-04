package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.TARGET_WAIT_MAX_MS

private val targetWaitRange = 0L..TARGET_WAIT_MAX_MS

internal val targetWaitProperty: SchemaProperty = integerProperty(ParameterName.WAIT_MS, targetWaitRange)

internal fun ToolArguments.targetWait(): Long? = longWithin(ParameterName.WAIT_MS, targetWaitRange)
