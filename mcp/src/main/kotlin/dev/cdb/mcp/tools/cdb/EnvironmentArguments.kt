package dev.cdb.mcp.tools.cdb

internal val environmentProperties: List<SchemaProperty> =
    listOf(
        stringProperty(ParameterName.LOCALE),
        stringProperty(ParameterName.TIME_ZONE),
        numberProperty(ParameterName.SCALE),
    )

private fun numberProperty(name: String): SchemaProperty = SchemaProperty(name, typeOf(NUMBER_TYPE))

internal fun ToolArguments.number(name: String): Double? = read(name, ArgumentText.A_NUMBER, ::asNumber)
