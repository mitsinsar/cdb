package dev.cdb.cli.mcp

import dev.cdb.cli.environment.GivenEnvironment
import dev.cdb.cli.text.numberText

internal fun givenEnvironmentOf(
    locale: String?,
    timeZone: String?,
    scale: Double?,
): GivenEnvironment = GivenEnvironment(locale, timeZone, scale?.let(::numberText), MCP_ENVIRONMENT_NAMES)
