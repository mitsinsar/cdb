package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.AssertText
import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.FindText
import com.mitsinsar.cdb.cli.accessibility.AccessibilityText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName

internal val checkParameters: Map<String, String> =
    mapOf(
        ParameterName.VALUE to AssertText.VALUE_OPTION_HELP,
        ParameterName.VALUE_CONTAINS to AssertText.VALUE_CONTAINS_OPTION_HELP,
        ParameterName.VALUE_REGEX to AssertText.VALUE_REGEX_OPTION_HELP,
        ParameterName.ENABLED to AssertText.ENABLED_OPTION_HELP,
        ParameterName.DISABLED to AssertText.DISABLED_OPTION_HELP,
        ParameterName.FOCUSED to AssertText.FOCUSED_OPTION_HELP,
        ParameterName.CHECKED to AssertText.CHECKED_OPTION_HELP,
        ParameterName.UNCHECKED to AssertText.UNCHECKED_OPTION_HELP,
        ParameterName.SELECTED to AssertText.SELECTED_OPTION_HELP,
    )

internal fun findParameters(): Map<String, String> =
    appParameters + selectorParameters +
        mapOf(
            ParameterName.TEXT to FindText.textHelp(ParameterName.CONTAINS),
            ParameterName.TAG to FindText.TAG_HELP,
            ParameterName.INDEX to FindText.INDEX_OPTION_HELP,
            ParameterName.VALUES_ONLY to FindText.VALUE_OPTION_HELP,
            ParameterName.AT to McpToolText.pointHelp(FindText.AT_MEANING),
            ParameterName.MARK to McpMarkText.markParameterHelp(FindText.VERB),
        )

internal fun assertParameters(): Map<String, String> =
    appParameters + selectorParameters + checkParameters +
        mapOf(
            ParameterName.TEXT to AssertText.textHelp(ParameterName.CONTAINS),
            ParameterName.TAG to AssertText.TAG_HELP,
            ParameterName.INDEX to AssertText.INDEX_OPTION_HELP,
            ParameterName.GONE to AssertText.GONE_OPTION_HELP,
            ParameterName.MARK to McpMarkText.markParameterHelp(AssertText.VERB),
        )

internal fun accessibilityParameters(): Map<String, String> =
    mapOf(
        ParameterName.APP to CliText.APP_OPTION_HELP,
        ParameterName.WINDOW to AccessibilityText.WINDOW_OPTION_HELP,
    )
