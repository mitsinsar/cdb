package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.window.DEFAULT_WINDOW_CLOSE_TIMEOUT_MS
import com.mitsinsar.cdb.cli.window.WindowChangeText
import com.mitsinsar.cdb.cli.window.WindowText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolTexts
import com.mitsinsar.cdb.protocol.request.WINDOW_CLOSE_MAX_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_COORDINATE
import com.mitsinsar.cdb.protocol.request.WINDOW_MAX_SIZE

private const val ACTION_HELP =
    "What to do with the window: focus brings it to the front and gives it keyboard focus (the only tool that " +
        "takes focus from other apps); move needs x and y; resize needs width and height; minimise and restore " +
        "apply to frames only; close asks it to close, as its close button does, and waits until it is gone."
private const val X_HELP =
    "Left edge of the window in screen points, for move only: -$WINDOW_MAX_COORDINATE to $WINDOW_MAX_COORDINATE."
private const val Y_HELP =
    "Top edge of the window in screen points, for move only: -$WINDOW_MAX_COORDINATE to $WINDOW_MAX_COORDINATE."
private const val WIDTH_HELP = "Width of the window in screen points, for resize only: 1 to $WINDOW_MAX_SIZE."
private const val HEIGHT_HELP = "Height of the window in screen points, for resize only: 1 to $WINDOW_MAX_SIZE."
private const val CLOSE_TIMEOUT_HELP =
    "How long to wait for the window to go, in milliseconds, for close only: 0 to $WINDOW_CLOSE_MAX_TIMEOUT_MS. " +
        "Default: $DEFAULT_WINDOW_CLOSE_TIMEOUT_MS."

internal val windowsTexts =
    ToolTexts(WindowText.WINDOWS_HELP, mapOf(ParameterName.APP to CliText.APP_OPTION_HELP))

internal val windowTexts =
    ToolTexts(
        WindowChangeText.WINDOW_HELP,
        mapOf(
            ParameterName.APP to CliText.APP_OPTION_HELP,
            ParameterName.WINDOW to WindowChangeText.WINDOW_OPTION_HELP,
            ParameterName.ACTION to ACTION_HELP,
            ParameterName.X to X_HELP,
            ParameterName.Y to Y_HELP,
            ParameterName.WIDTH to WIDTH_HELP,
            ParameterName.HEIGHT to HEIGHT_HELP,
            ParameterName.TIMEOUT_MS to CLOSE_TIMEOUT_HELP,
        ),
    )
