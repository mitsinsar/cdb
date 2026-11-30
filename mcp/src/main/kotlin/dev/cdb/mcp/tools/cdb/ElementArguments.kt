package dev.cdb.mcp.tools.cdb

internal const val FIRST_INDEX = 0

internal val containsProperty: SchemaProperty = booleanProperty(ParameterName.CONTAINS)

internal val roleProperty: SchemaProperty = stringProperty(ParameterName.ROLE)

internal val regexProperty: SchemaProperty = booleanProperty(ParameterName.REGEX)

internal val indexProperty: SchemaProperty = integerProperty(ParameterName.INDEX, FIRST_INDEX.toLong())

internal fun ToolArguments.contains(): Boolean = flag(ParameterName.CONTAINS)

internal fun ToolArguments.index(): Int? = int(ParameterName.INDEX, FIRST_INDEX)

internal fun ToolArguments.role(): String? = string(ParameterName.ROLE)

internal fun ToolArguments.regex(): Boolean = flag(ParameterName.REGEX)
