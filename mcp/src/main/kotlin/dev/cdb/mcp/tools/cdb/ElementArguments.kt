package dev.cdb.mcp.tools.cdb

internal const val FIRST_INDEX = 0

internal val containsProperty: SchemaProperty = booleanProperty(ParameterName.CONTAINS)

internal val indexProperty: SchemaProperty = integerProperty(ParameterName.INDEX, FIRST_INDEX.toLong())

internal fun ToolArguments.contains(): Boolean = flag(ParameterName.CONTAINS)

internal fun ToolArguments.index(): Int? = int(ParameterName.INDEX, FIRST_INDEX)
