package com.mitsinsar.cdb.integration

import java.io.Writer
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val CLI_PROPERTY = "cdb.cli"
private const val FIRST_LINE_TIMEOUT_MS = 60_000L
private const val EXIT_TIMEOUT_MS = 30_000L
private const val STDERR_FILE_NAME = "cdb-inspect.stderr"

class InspectProcess private constructor(
    private val process: Process,
    private val stderrFile: Path,
) : AutoCloseable {
    private val firstLine = CompletableFuture<String?>()

    init {
        thread(isDaemon = true, name = "cdb-inspect-stdout") { readStdout() }
    }

    fun awaitFirstLine(): String {
        val line = firstLine.get(FIRST_LINE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        return checkNotNull(line) { "cdb inspect closed stdout without an address. Stderr:\n${readTail(stderrFile)}" }
    }

    override fun close() {
        process.descendants().forEach(ProcessHandle::destroy)
        process.destroy()
        if (process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)) return
        process.descendants().forEach(ProcessHandle::destroyForcibly)
        process.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    private fun readStdout() {
        process.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            firstLine.complete(reader.readLine())
            reader.transferTo(Writer.nullWriter())
        }
    }

    companion object {
        fun start(
            cdbHome: Path,
            pid: Long,
        ): InspectProcess {
            val cli = checkNotNull(System.getProperty(CLI_PROPERTY)) { "System property $CLI_PROPERTY is not set" }
            val stderrFile = cdbHome.resolve(STDERR_FILE_NAME)
            val builder =
                ProcessBuilder(cli, "inspect", "--no-open", "--json", "-a", pid.toString())
                    .redirectError(stderrFile.toFile())
            builder.environment()["CDB_HOME"] = cdbHome.toString()
            builder.environment()["JAVA_HOME"] = System.getProperty("java.home")
            return InspectProcess(builder.start(), stderrFile)
        }
    }
}
