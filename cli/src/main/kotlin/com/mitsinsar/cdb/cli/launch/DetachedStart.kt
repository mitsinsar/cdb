package com.mitsinsar.cdb.cli.launch

import java.io.File
import java.nio.file.Path

private const val NOHUP = "nohup"
private const val PATH_VARIABLE = "PATH"

// A detached app must outlive the terminal that started it. nohup starts it with the hangup signal ignored, and
// the JVM keeps an ignored hangup ignored instead of running its shutdown on it, so closing the terminal leaves
// the app running. Without nohup the app may stop when the terminal closes.
internal fun findNohup(
    environment: Map<String, String>,
    isExecutable: (Path) -> Boolean,
): Path? =
    environment[PATH_VARIABLE]
        .orEmpty()
        .split(File.pathSeparator)
        .filter(String::isNotEmpty)
        .map { folder -> Path.of(folder, NOHUP) }
        .firstOrNull(isExecutable)

internal fun detachedCommand(
    command: List<String>,
    nohup: Path?,
): List<String> {
    if (nohup == null) return command
    return listOf(nohup.toString()) + command
}
