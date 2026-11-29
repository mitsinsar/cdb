package dev.cdb.cli.mcp

import dev.cdb.cli.CliText
import dev.cdb.cli.InputText
import dev.cdb.cli.ScreenshotText
import dev.cdb.cli.TapText
import dev.cdb.cli.launch.LaunchText
import java.nio.file.Path

internal object McpToolText {
    const val MILLISECONDS = "in milliseconds"
    const val SCREENSHOT_HELP = "Take ${ScreenshotText.SCREENSHOT_SUBJECT}"
    const val TYPED_TEXT_HELP = "Text to type. ${InputText.TYPED_TEXT_RULE}"
    const val AT_HELP = "${TapText.AT_MEANING}, as an object with x and y."
    const val COMMAND_HELP = "Any command to run, as a list of words: ${LaunchText.COMMAND_MEANING}"
    const val ENV_HELP = "${LaunchText.ENV_MEANING}: one per key and value."
    val MAX_DEPTH_HELP =
        CliText.MAX_DEPTH_RULE.replaceFirstChar(Char::uppercaseChar) +
            " Only the text is cut; structuredContent keeps every node the filter keeps."

    fun noSuchFolder(
        parameter: String,
        path: Path,
    ): String = "$parameter must be an existing folder, and $path is not one."
}
