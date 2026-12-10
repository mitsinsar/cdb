package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.isWindows
import java.io.File
import java.nio.file.Path

private const val NOHUP = "nohup"
private const val PATH_VARIABLE = "PATH"

// A detached app must outlive the terminal that started it. nohup starts it with the hangup signal ignored, and
// the JVM keeps an ignored hangup ignored instead of running its shutdown on it, so closing the terminal leaves
// the app running. Without nohup the app may stop when the terminal closes. Java starts a process on Windows with
// its own hidden console (CREATE_NO_WINDOW), so closing the terminal does not reach it there.
internal sealed interface HangupGuard {
    data class Nohup(
        val path: Path,
    ) : HangupGuard

    data object Missing : HangupGuard

    data object NotNeeded : HangupGuard
}

internal fun hangupGuardFor(
    osName: String,
    environment: Map<String, String>,
    isExecutable: (Path) -> Boolean,
): HangupGuard {
    if (isWindows(osName)) return HangupGuard.NotNeeded
    val nohup = findNohup(environment, isExecutable) ?: return HangupGuard.Missing
    return HangupGuard.Nohup(nohup)
}

private fun findNohup(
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
    guard: HangupGuard,
): List<String> {
    if (guard !is HangupGuard.Nohup) return command
    return listOf(guard.path.toString()) + command
}
