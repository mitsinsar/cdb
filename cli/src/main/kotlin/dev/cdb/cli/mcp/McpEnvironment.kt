package dev.cdb.cli.mcp

import dev.cdb.cli.environment.GivenEnvironment
import dev.cdb.cli.text.numberText
import dev.cdb.mcp.tools.cdb.ScaleSetting

internal fun givenEnvironmentOf(
    locale: String?,
    timeZone: String?,
    scale: ScaleSetting?,
): GivenEnvironment = GivenEnvironment(locale, timeZone, scale?.let(::scaleText), MCP_ENVIRONMENT_NAMES)

private fun scaleText(scale: ScaleSetting): String =
    when (scale) {
        is ScaleSetting.Value -> numberText(scale.scale)
        is ScaleSetting.Text -> scale.text
    }
