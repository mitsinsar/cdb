package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.environment.GivenEnvironment
import com.mitsinsar.cdb.cli.text.numberText
import com.mitsinsar.cdb.mcp.tools.cdb.ScaleSetting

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
