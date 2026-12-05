package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.FIRST_MARK_NUMBER

internal const val FIRST_INDEX = 0

internal val containsProperty: SchemaProperty = booleanProperty(ParameterName.CONTAINS)

internal val roleProperty: SchemaProperty = stringProperty(ParameterName.ROLE)

internal val regexProperty: SchemaProperty = booleanProperty(ParameterName.REGEX)

internal val noScrollProperty: SchemaProperty = booleanProperty(ParameterName.NO_SCROLL)

internal val indexProperty: SchemaProperty = integerProperty(ParameterName.INDEX, FIRST_INDEX.toLong())

internal val elementProperties: List<SchemaProperty> =
    listOf(
        appProperty,
        windowProperty,
        stringProperty(ParameterName.TEXT),
        stringProperty(ParameterName.TAG),
        containsProperty,
        indexProperty,
        roleProperty,
        regexProperty,
    )

internal fun ToolArguments.contains(): Boolean = flag(ParameterName.CONTAINS)

internal fun ToolArguments.noScroll(): Boolean = flag(ParameterName.NO_SCROLL)

internal fun ToolArguments.index(): Int? = int(ParameterName.INDEX, FIRST_INDEX)

internal fun ToolArguments.role(): String? = string(ParameterName.ROLE)

internal fun ToolArguments.regex(): Boolean = flag(ParameterName.REGEX)

internal fun markProperty(name: String): SchemaProperty = integerProperty(name, FIRST_MARK_NUMBER.toLong())

internal fun ToolArguments.mark(name: String): Int? = int(name, FIRST_MARK_NUMBER)
