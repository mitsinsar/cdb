package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.dialog.FileDialogText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolTexts

private const val PATHS_HELP = "Absolute paths of the files or folders to choose."

internal val dialogChooseTexts =
    ToolTexts(
        FileDialogText.CHOOSE_HELP,
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.WINDOW to FileDialogText.WINDOW_OPTION_HELP,
            ParameterName.PATHS to PATHS_HELP,
        ),
    )

internal val dialogCancelTexts =
    ToolTexts(
        FileDialogText.CANCEL_HELP,
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.WINDOW to FileDialogText.WINDOW_OPTION_HELP,
        ),
    )
