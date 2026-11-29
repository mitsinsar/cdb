package dev.cdb.cli.launch

import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

internal const val LOG_TAIL_LINES = 20
private const val LOGS_FOLDER = "logs"
private const val LOG_EXTENSION = ".log"
private const val POSIX_VIEW = "posix"
private const val OWNER_READ_WRITE = "rw-------"

internal fun defaultLogFile(
    cdbHome: Path,
    launchId: String,
): Path = cdbHome.resolve(LOGS_FOLDER).resolve("$launchId$LOG_EXTENSION")

internal fun createLogFile(logFile: Path) {
    logFile.toAbsolutePath().parent?.let(Files::createDirectories)
    if (Files.exists(logFile)) return
    if (!isPosix()) {
        Files.createFile(logFile)
        return
    }
    Files.createFile(logFile, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(OWNER_READ_WRITE)))
}

internal fun readLogTail(logFile: Path): List<String> {
    val text = runCatching { String(Files.readAllBytes(logFile), Charsets.UTF_8) }.getOrDefault("")
    return text.lines().dropLastWhile(String::isEmpty).takeLast(LOG_TAIL_LINES)
}

// A log left behind is harmless, so failing to delete it must not hide why the app did not start.
internal fun deleteUnusedLog(logFile: Path) {
    runCatching { Files.deleteIfExists(logFile) }
}

private fun isPosix(): Boolean = POSIX_VIEW in FileSystems.getDefault().supportedFileAttributeViews()
