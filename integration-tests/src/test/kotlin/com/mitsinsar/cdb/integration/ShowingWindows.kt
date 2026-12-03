package com.mitsinsar.cdb.integration

import java.nio.file.Path

const val OFF_SCREEN_POSITION = "-19000,-19500"
private const val WINDOW_TIMEOUT_MS = 10_000L

fun windowLinesOf(cdbHome: Path): List<String> =
    runCli(cdbHome, listOf("windows")).stdout.lines().filter { line -> line.isNotBlank() }

fun awaitWindowLines(
    cdbHome: Path,
    count: Int,
): List<String> =
    awaitValue(WINDOW_TIMEOUT_MS) { windowLinesOf(cdbHome).takeIf { lines -> lines.size == count } }
        ?: windowLinesOf(cdbHome)

fun openDialog(cdbHome: Path): List<String> {
    runCli(cdbHome, listOf("tap", "Open dialog"))
    return awaitWindowLines(cdbHome, count = 2)
}
