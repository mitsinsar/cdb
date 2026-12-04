package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.menu.MenuText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolTexts

private const val PATH_HELP =
    "Menu names down to the item to choose, such as [\"View\", \"Work\"]. Leave it out or empty to list the menus."

internal val menuTexts =
    ToolTexts(
        MenuText.HELP,
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.WINDOW to MenuText.WINDOW_OPTION_HELP,
            ParameterName.PATH to PATH_HELP,
        ),
    )
