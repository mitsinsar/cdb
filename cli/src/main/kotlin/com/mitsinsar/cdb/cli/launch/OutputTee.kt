package com.mitsinsar.cdb.cli.launch

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import kotlin.concurrent.thread

private const val COPY_BUFFER_BYTES = 8_192
private const val DRAIN_TIMEOUT_MS = 1_000L
private const val OUTPUT_THREAD_NAME = "cdb-launch-output"
private const val ERROR_THREAD_NAME = "cdb-launch-error"

internal class OutputTee private constructor(
    private val log: OutputStream,
    private val copiers: List<Thread>,
) : AutoCloseable {
    override fun close() {
        copiers.forEach { copier -> copier.join(DRAIN_TIMEOUT_MS) }
        synchronized(log) { log.close() }
    }

    companion object {
        fun start(
            process: Process,
            logFile: Path,
        ): OutputTee {
            val log = Files.newOutputStream(logFile, StandardOpenOption.CREATE, StandardOpenOption.APPEND)
            val copiers =
                listOf(
                    copyThread(OUTPUT_THREAD_NAME) { copyBoth(process.inputStream, System.out, log) },
                    copyThread(ERROR_THREAD_NAME) { copyBoth(process.errorStream, System.err, log) },
                )
            return OutputTee(log, copiers)
        }
    }
}

private fun copyThread(
    name: String,
    copy: () -> Unit,
): Thread = thread(isDaemon = true, name = name) { copy() }

private fun copyBoth(
    source: InputStream,
    console: PrintStream,
    log: OutputStream,
) {
    try {
        source.use { input -> copyUntilEnd(input, console, log) }
    } catch (ignoredStreamClosed: IOException) {
        return
    }
}

private fun copyUntilEnd(
    input: InputStream,
    console: PrintStream,
    log: OutputStream,
) {
    val buffer = ByteArray(COPY_BUFFER_BYTES)
    var count = input.read(buffer)
    while (count >= 0) {
        console.write(buffer, 0, count)
        console.flush()
        synchronized(log) {
            log.write(buffer, 0, count)
            log.flush()
        }
        count = input.read(buffer)
    }
}
