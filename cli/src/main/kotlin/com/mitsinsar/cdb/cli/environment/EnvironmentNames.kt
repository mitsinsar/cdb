package com.mitsinsar.cdb.cli.environment

private const val FLAG_VALUE_SEPARATOR = " "

internal data class EnvironmentNames(
    val locale: String,
    val timeZone: String,
    val scale: String,
    val jvmArg: String,
    val valueSeparator: String,
)

internal val CLI_ENVIRONMENT_NAMES =
    EnvironmentNames(
        locale = LOCALE_FLAG,
        timeZone = TIME_ZONE_FLAG,
        scale = SCALE_FLAG,
        jvmArg = JVM_ARG_FLAG,
        valueSeparator = FLAG_VALUE_SEPARATOR,
    )
