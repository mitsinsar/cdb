package com.mitsinsar.cdb.mcp.tools.cdb

internal fun stepsProperty(
    name: String,
    range: IntRange,
): SchemaProperty = integerProperty(name, range.toLongRange())

internal fun ToolArguments.steps(
    name: String,
    range: IntRange,
): Int? = longWithin(name, range.toLongRange())?.toInt()

internal fun ToolArguments.longWithin(
    name: String,
    range: LongRange,
): Long? =
    read(name, ArgumentText.integerWithin(range)) { value ->
        asWholeNumber(value)?.takeIf { number -> number in range }
    }

private fun IntRange.toLongRange(): LongRange = first.toLong()..last.toLong()
