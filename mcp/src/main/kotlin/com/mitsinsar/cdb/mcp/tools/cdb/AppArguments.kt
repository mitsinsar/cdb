package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.json.jsonObject

internal val appProperty: SchemaProperty = stringProperty(ParameterName.APP)

internal val windowProperty: SchemaProperty =
    SchemaProperty(ParameterName.WINDOW, jsonObject(SCHEMA_TYPE to stringArray(listOf(STRING_TYPE, INTEGER_TYPE))))

internal fun ToolArguments.app(): String? = string(ParameterName.APP)

internal fun ToolArguments.window(): String? =
    read(ParameterName.WINDOW, ArgumentText.A_STRING_OR_AN_INTEGER) { value ->
        asString(value) ?: asWholeNumber(value)?.toString()
    }
