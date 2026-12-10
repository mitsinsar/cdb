@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val STOP_TIMEOUT_MS = 10_000L
private const val RELEASE_TIMEOUT_MS = 30_000L
private const val RELEASE_PROBE_SUFFIX = ".release-probe"

fun <T> withLaunchCleanup(
    cdbHome: Path,
    use: () -> T,
): T =
    try {
        use()
    } finally {
        stopLaunchedProcesses(cdbHome)
        awaitFilesReleased(cdbHome)
    }

// Windows keeps a file held for a moment after the process that wrote it exits, and a held file cannot be renamed or
// deleted, so the temporary folder could not be removed.
fun awaitFilesReleased(folder: Path) {
    awaitCondition(RELEASE_TIMEOUT_MS) { heldFilesIn(folder).isEmpty() }
}

private fun heldFilesIn(folder: Path): List<Path> {
    if (!Files.isDirectory(folder)) return emptyList()
    val files = Files.walk(folder).use { paths -> paths.filter(Files::isRegularFile).toList() }
    return files.filterNot(::canBeRenamed)
}

private fun canBeRenamed(file: Path): Boolean {
    val probe = file.resolveSibling(file.fileName.toString() + RELEASE_PROBE_SUFFIX)
    if (runCatching { Files.move(file, probe) }.isFailure) return false
    Files.move(probe, file)
    return true
}

fun processesUsing(cdbHome: Path): List<ProcessHandle> = processesMentioning(cdbHome.toString())

fun processesMentioning(text: String): List<ProcessHandle> =
    ProcessHandle
        .allProcesses()
        .filter { process ->
            process
                .info()
                .commandLine()
                .orElse("")
                .contains(text)
        }.toList()

fun stopProcesses(processes: List<ProcessHandle>) {
    processes.forEach(ProcessHandle::destroy)
    processes.forEach(::awaitExitOrForce)
}

fun liveApps(cdbHome: Path): List<PortFile> =
    AppDirectory(cdbHome, ::isProcessAlive, System.err::println).readLiveApps()

private fun stopLaunchedProcesses(cdbHome: Path) {
    val portFileProcesses = liveApps(cdbHome).mapNotNull { app -> ProcessHandle.of(app.pid).orElse(null) }
    stopProcesses((portFileProcesses + processesUsing(cdbHome)).distinctBy(ProcessHandle::pid))
}

private fun awaitExitOrForce(process: ProcessHandle) {
    if (awaitCondition(STOP_TIMEOUT_MS) { !process.isAlive }) return
    process.destroyForcibly()
    process.onExit().get(STOP_TIMEOUT_MS, TimeUnit.MILLISECONDS)
}
