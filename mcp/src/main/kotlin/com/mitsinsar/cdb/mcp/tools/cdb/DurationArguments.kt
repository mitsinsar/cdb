package com.mitsinsar.cdb.mcp.tools.cdb

private const val SHORTEST_DURATION_MS = 0L

internal fun durationProperty(name: String): SchemaProperty = integerProperty(name, SHORTEST_DURATION_MS)

internal fun ToolArguments.duration(name: String): Long? = long(name, SHORTEST_DURATION_MS)
