package com.mitsinsar.cdb.integration

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

const val STARTUP_TIMEOUT_MS = 30_000L
internal const val SAMPLE_STDERR_FILE_NAME = "sample-app.stderr"
internal const val SAMPLE_STDOUT_FILE_NAME = "sample-app.stdout"
internal const val SAMPLE_MAIN_CLASS = "com.mitsinsar.cdb.sample.SampleAppKt"
private const val EXIT_TIMEOUT_MS = 10_000L
private const val STDERR_TAIL_LINES = 40
const val READY_LINE = "cdb-sample: ready"

internal fun awaitSampleReady(
    process: Process,
    stdoutFile: Path,
    stderrFile: Path,
) {
    val isReady = awaitCondition(STARTUP_TIMEOUT_MS, keepWaiting = process::isAlive) { hasReadyLine(stdoutFile) }
    check(isReady) {
        "Sample app printed no \"$READY_LINE\" within $STARTUP_TIMEOUT_MS ms. Stderr:\n${readTail(stderrFile)}"
    }
}

internal fun stopSampleProcess(process: Process) {
    process.descendants().forEach(ProcessHandle::destroy)
    process.destroy()
    if (process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)) return
    process.descendants().forEach(ProcessHandle::destroyForcibly)
    process.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
}

// Windows can keep a file open for a moment after the process writing it has exited, and the test's temporary
// folder cannot be removed while a file in it is open.
internal fun deleteSampleOutputsOnceReleased(folder: Path) {
    listOf(SAMPLE_STDOUT_FILE_NAME, SAMPLE_STDERR_FILE_NAME).map(folder::resolve).forEach { file ->
        awaitCondition(EXIT_TIMEOUT_MS) { runCatching { Files.deleteIfExists(file) }.isSuccess }
    }
}

internal fun readTail(file: Path): String {
    if (!Files.exists(file)) return ""
    return Files.readAllLines(file).takeLast(STDERR_TAIL_LINES).joinToString("\n")
}

private fun hasReadyLine(stdoutFile: Path): Boolean =
    Files.exists(stdoutFile) && Files.readAllLines(stdoutFile).contains(READY_LINE)
