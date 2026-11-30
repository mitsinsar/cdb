package dev.cdb.mcp.tools.cdb

private const val FEWEST_STEPS = 1L

internal fun stepsProperty(
    name: String,
    mostSteps: Int,
): SchemaProperty = integerProperty(name, FEWEST_STEPS..mostSteps.toLong())

internal fun ToolArguments.steps(
    name: String,
    mostSteps: Int,
): Int? = longWithin(name, FEWEST_STEPS..mostSteps.toLong())?.toInt()

internal fun ToolArguments.longWithin(
    name: String,
    range: LongRange,
): Long? =
    read(name, ArgumentText.integerWithin(range)) { value ->
        asWholeNumber(value)?.takeIf { number -> number in range }
    }
