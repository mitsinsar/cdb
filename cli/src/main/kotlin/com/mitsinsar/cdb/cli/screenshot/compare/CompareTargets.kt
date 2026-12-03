package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.screenshot.absolutePathOf
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private const val PNG_EXTENSION = ".png"
private const val EXTENSION_SEPARATOR = "."

internal fun diffPathOf(
    settings: CompareSettings,
    output: Path,
): Path = settings.diff ?: defaultDiffPathOf(output)

internal fun sameFileProblemOf(
    settings: CompareSettings,
    output: Path,
): CommandFailure? {
    val baseline = settings.baseline
    val names = settings.names
    if (isSameFile(baseline, output)) return refused(CompareRefusalText.outputIsBaseline(baseline, names))
    val diffPath = diffPathOf(settings, output)
    if (isSameFile(baseline, diffPath)) return refused(CompareRefusalText.diffIsBaseline(baseline, names))
    if (isSameFile(output, diffPath)) return refused(CompareRefusalText.diffIsOutput(output, names))
    return null
}

private fun defaultDiffPathOf(output: Path): Path {
    val stem = output.fileName.toString().substringBeforeLast(EXTENSION_SEPARATOR)
    return output.resolveSibling("$stem$DIFF_FILE_SUFFIX$PNG_EXTENSION")
}

private fun isSameFile(
    first: Path,
    second: Path,
): Boolean {
    if (absolutePathOf(first) == absolutePathOf(second)) return true
    if (!Files.exists(first) || !Files.exists(second)) return false
    return try {
        Files.isSameFile(first, second)
    } catch (_: IOException) {
        false
    }
}

private fun refused(message: String): CommandFailure = CommandFailure(ExitCode.BAD_USAGE, message)
