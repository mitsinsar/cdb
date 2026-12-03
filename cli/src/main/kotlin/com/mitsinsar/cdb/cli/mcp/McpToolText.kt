package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.ScreenshotText
import com.mitsinsar.cdb.cli.TapText
import com.mitsinsar.cdb.cli.launch.LaunchText
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import java.nio.file.Path

internal object McpToolText {
    const val MILLISECONDS = "in milliseconds"
    const val SCREENSHOT_HELP =
        "Take ${ScreenshotText.SCREENSHOT_SUBJECT} Give text, tag, role or mark to capture one element, " +
            "or allWindows for one image per window. " +
            "Give output to save it, and compare to check it against a baseline."
    const val TYPED_TEXT_HELP =
        "Text to type. ${InputText.TYPED_TEXT_RULE} Empty, with ${ParameterName.CLEAR} true, to only clear the field."
    const val CLIPBOARD_TEXT_HELP = "Text to put on the clipboard."
    const val PASTED_TEXT_HELP = "Text to paste."
    val AT_HELP = pointHelp(TapText.AT_MEANING)
    const val COMMAND_HELP = "Any command to run, as a list of words: ${LaunchText.COMMAND_MEANING}"
    val BUNDLE_OR_COMMAND = "Give ${quoted(ParameterName.BUNDLE)} or ${quoted(ParameterName.COMMAND)}, not both."

    fun notAPackagedApp(bundle: String): String =
        "${quoted(ParameterName.BUNDLE)} $bundle is not a packaged app (a .app or a createDistributable folder)."

    const val ENV_HELP = "${LaunchText.ENV_MEANING}: one per key and value."
    const val CWD_HELP =
        "${LaunchText.CWD_MEANING} Relative ${ParameterName.JAR}, ${ParameterName.CLASSPATH} and " +
            "${ParameterName.DATA_DIR} paths are still read from the current one. " +
            "With ${ParameterName.GRADLE}, the Gradle project to run instead: the app runs in the task's own " +
            "working directory, and a relative ${ParameterName.DATA_DIR} is still read from the current one."
    val MAX_DEPTH_HELP =
        CliText.MAX_DEPTH_RULE.replaceFirstChar(Char::uppercaseChar) +
            " Only the text is cut; structuredContent keeps every node the filter keeps."

    const val OUTPUT_HELP = "${ScreenshotText.OUTPUT_OPTION_HELP} Needed with ${ParameterName.COMPARE}."
    const val ALL_WINDOWS_HELP = "Capture every showing window, one image each. Not with window, marks or an element."

    fun savedTo(path: Path): String = "Saved to $path."

    fun pointHelp(meaning: String): String = "$meaning, as an object with x and y."

    fun pointListHelp(
        meaning: String,
        mostPoints: Int,
    ): String = "$meaning, as objects with x and y in the order passed; at most $mostPoints."

    fun sourceRestarted(after: Long): String =
        "The log started again since sequence number $after (the app or its capture restarted), " +
            "so every kept line is shown."

    fun noSuchFolder(
        parameter: String,
        path: Path,
    ): String = "$parameter must be an existing folder, and $path is not one."
}
