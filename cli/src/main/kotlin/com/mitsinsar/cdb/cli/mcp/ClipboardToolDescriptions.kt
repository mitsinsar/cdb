package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.PasteText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName

internal fun clipboardGetParameters(): Map<String, String> = mapOf(ParameterName.APP to CliText.APP_OPTION_HELP)

internal fun clipboardSetParameters(): Map<String, String> =
    clipboardGetParameters() + mapOf(ParameterName.TEXT to McpToolText.CLIPBOARD_TEXT_HELP)

internal fun pasteParameters(): Map<String, String> =
    appParameters + selectorParameters + noScrollParameters +
        optionalTargetWaitParameters(ParameterName.INTO, ParameterName.INTO_TAG, ParameterName.INTO_MARK) +
        mapOf(
            ParameterName.TEXT to McpToolText.PASTED_TEXT_HELP,
            ParameterName.INTO to PasteText.intoHelp(ParameterName.CONTAINS),
            ParameterName.INTO_TAG to PasteText.INTO_TAG_OPTION_HELP,
            ParameterName.NO_RESTORE to PasteText.NO_RESTORE_OPTION_HELP,
            ParameterName.INTO_MARK to McpMarkText.markParameterHelp("tap before pasting"),
        )
