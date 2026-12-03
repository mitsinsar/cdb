package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.json.jsonObject

internal val environmentProperties: List<SchemaProperty> =
    listOf(
        stringProperty(ParameterName.LOCALE),
        stringProperty(ParameterName.TIME_ZONE),
        SchemaProperty(ParameterName.SCALE, jsonObject(SCHEMA_TYPE to stringArray(listOf(NUMBER_TYPE, STRING_TYPE)))),
    )

internal fun ToolArguments.scale(): ScaleSetting? =
    read(ParameterName.SCALE, ArgumentText.A_NUMBER_OR_A_STRING) { value ->
        asNumber(value)?.let(ScaleSetting::Value) ?: asString(value)?.let(ScaleSetting::Text)
    }
