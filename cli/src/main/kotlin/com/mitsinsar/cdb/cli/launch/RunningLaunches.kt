package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.AppDirectoryException
import java.nio.file.Path

internal class RunningLaunches(
    private val directory: AppDirectory,
    private val commandLines: () -> List<String>,
) {
    fun copyInUseCheck(): (Path) -> Boolean {
        val launchIds = liveLaunchIds() ?: return { _ -> true }
        val lines = commandLines()
        return { folder -> isRunning(folder, launchIds, lines) }
    }

    private fun isRunning(
        folder: Path,
        launchIds: Set<String>,
        lines: List<String>,
    ): Boolean = folder.fileName.toString() in launchIds || lines.any { line -> line.contains(folder.toString()) }

    // When the port files cannot be read nothing can be shown to be finished, so every copy is kept.
    private fun liveLaunchIds(): Set<String>? =
        try {
            directory.readLiveApps().mapNotNull { app -> app.launchId }.toSet()
        } catch (_: AppDirectoryException) {
            null
        }
}

internal fun liveCommandLines(): List<String> =
    ProcessHandle
        .allProcesses()
        .map { handle -> commandLineOf(handle.info()) }
        .toList()

private fun commandLineOf(info: ProcessHandle.Info): String {
    val arguments = info.arguments().map { values -> values.joinToString(" ") }.orElse("")
    return info.commandLine().orElse(arguments)
}
