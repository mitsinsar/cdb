package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.discovery.createOwnerOnlyFile
import java.nio.file.Files
import java.nio.file.Path

internal const val LOG_TAIL_LINES = 20
private const val LOGS_FOLDER = "logs"
private const val LOG_EXTENSION = ".log"

internal fun defaultLogFile(
    cdbHome: Path,
    launchId: String,
): Path = cdbHome.resolve(LOGS_FOLDER).resolve("$launchId$LOG_EXTENSION")

internal fun createLogFile(logFile: Path) {
    logFile.toAbsolutePath().parent?.let(Files::createDirectories)
    createOwnerOnlyFile(logFile)
}

internal fun readLogTail(logFile: Path): List<String> {
    val text = runCatching { String(Files.readAllBytes(logFile), Charsets.UTF_8) }.getOrDefault("")
    return text.lines().dropLastWhile(String::isEmpty).takeLast(LOG_TAIL_LINES)
}

// A log left behind is harmless, so failing to delete it must not hide why the app did not start.
internal fun deleteUnusedLog(logFile: Path) {
    runCatching { Files.deleteIfExists(logFile) }
}
