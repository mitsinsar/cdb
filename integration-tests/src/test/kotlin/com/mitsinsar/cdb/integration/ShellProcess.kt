package com.mitsinsar.cdb.integration

import java.io.InputStream
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val CLI_PROPERTY = "cdb.cli"
private const val EXIT_TIMEOUT_MS = 60_000L
private const val READER_JOIN_TIMEOUT_MS = 10_000L

data class ShellOutcome(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
)

class ShellProcess private constructor(
    private val process: Process,
) : AutoCloseable {
    private val stdout = StringBuilder()
    private val stderr = StringBuilder()
    private val stdoutReader = thread(isDaemon = true) { readAll(process.inputStream, stdout) }
    private val stderrReader = thread(isDaemon = true) { readAll(process.errorStream, stderr) }

    fun finishWith(input: String): ShellOutcome {
        process.outputStream.bufferedWriter(Charsets.UTF_8).use { writer -> writer.write(input) }
        val hasExited = process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        check(hasExited) { "cdb shell did not exit. Stderr: ${textOf(stderr)}" }
        stdoutReader.join(READER_JOIN_TIMEOUT_MS)
        stderrReader.join(READER_JOIN_TIMEOUT_MS)
        return ShellOutcome(process.exitValue(), textOf(stdout), textOf(stderr))
    }

    override fun close() {
        process.descendants().forEach(ProcessHandle::destroy)
        process.destroy()
        if (process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)) return
        process.descendants().forEach(ProcessHandle::destroyForcibly)
        process.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    companion object {
        fun start(
            cdbHome: Path,
            app: String,
        ): ShellProcess {
            val cli = checkNotNull(System.getProperty(CLI_PROPERTY)) { "System property $CLI_PROPERTY is not set" }
            val builder = ProcessBuilder(cli, "shell", "-a", app)
            builder.environment()["CDB_HOME"] = cdbHome.toString()
            builder.environment()["JAVA_HOME"] = System.getProperty("java.home")
            return ShellProcess(builder.start())
        }
    }
}

private fun textOf(output: StringBuilder): String = synchronized(output) { output.toString() }

private fun readAll(
    stream: InputStream,
    into: StringBuilder,
) {
    stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
        lines.forEach { line -> synchronized(into) { into.appendLine(line) } }
    }
}
