package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.discovery.AgentProperties
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileCodec
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

private const val SLEEPING_HOST_MAIN_CLASS = "com.mitsinsar.cdb.agent.SleepingHost"

data class HostSpec(
    val mainClass: String,
    val stdoutFile: Path,
    val jvmArguments: List<String> = emptyList(),
)

private data class HostOutputs(
    val stderrFile: Path,
    val stdoutFile: Path?,
)

class HostProcess private constructor(
    private val process: Process,
    private val cdbHome: Path,
    private val outputs: HostOutputs,
) : AutoCloseable {
    private val commandWriter = process.outputStream.bufferedWriter(StandardCharsets.UTF_8)

    val pid: Long get() = process.pid()

    val portFilePath: Path get() = PortFileLocation.pathFor(cdbHome, process.pid())

    fun awaitPortFile(): PortFile {
        val hasPortFile = awaitCondition { Files.exists(portFilePath) }
        check(hasPortFile) { "No port file at $portFilePath. Stderr: ${readStderr()}" }
        val decoded = PortFileCodec.decode(Files.readString(portFilePath))
        check(decoded is DecodeResult.Decoded) { "Unreadable port file: $decoded" }
        return decoded.value
    }

    fun send(line: String) {
        commandWriter.write(line)
        commandWriter.newLine()
        commandWriter.flush()
    }

    fun awaitStderrContaining(text: String): Boolean = awaitCondition { readStderr().contains(text) }

    fun awaitStdoutContaining(text: String): Boolean =
        awaitCondition { String(readStdoutBytes(), StandardCharsets.UTF_8).contains(text) }

    fun readStdoutBytes(): ByteArray {
        val file = checkNotNull(outputs.stdoutFile) { "This host's stdout is discarded" }
        return if (Files.exists(file)) Files.readAllBytes(file) else ByteArray(0)
    }

    fun awaitAliveFor(milliseconds: Long): Boolean = !process.waitFor(milliseconds, TimeUnit.MILLISECONDS)

    // Destroying a process on Windows ends it without running its shutdown hooks, so a sleeping host is asked to
    // exit the way an app quits.
    fun exitNormally(): Boolean {
        send(SleepingHost.EXIT_LINE)
        return process.waitFor(AWAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    override fun close() {
        process.destroyForcibly()
        process.waitFor(AWAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        listOfNotNull(outputs.stderrFile, outputs.stdoutFile).forEach(::deleteOnceReleased)
    }

    // Windows can keep a file open for a moment after the process writing it has exited, and the test's temporary
    // folder cannot be removed while a file in it is open.
    private fun deleteOnceReleased(file: Path) {
        awaitCondition { runCatching { Files.deleteIfExists(file) }.isSuccess }
    }

    private fun readStderr(): String =
        if (Files.exists(outputs.stderrFile)) Files.readString(outputs.stderrFile) else ""

    companion object {
        fun start(
            cdbHome: Path,
            stderrFile: Path,
        ): HostProcess {
            val process =
                ProcessBuilder(agentWords(cdbHome) + hostWords(SLEEPING_HOST_MAIN_CLASS))
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(stderrFile.toFile())
                    .start()
            return HostProcess(process, cdbHome, HostOutputs(stderrFile, stdoutFile = null))
        }

        fun start(
            cdbHome: Path,
            stderrFile: Path,
            spec: HostSpec,
        ): HostProcess {
            val process =
                ProcessBuilder(agentWords(cdbHome) + spec.jvmArguments + hostWords(spec.mainClass))
                    .redirectOutput(spec.stdoutFile.toFile())
                    .redirectError(stderrFile.toFile())
                    .start()
            return HostProcess(process, cdbHome, HostOutputs(stderrFile, spec.stdoutFile))
        }

        fun startWithoutAgent(
            cdbHome: Path,
            stderrFile: Path,
        ): HostProcess {
            val process =
                ProcessBuilder(listOf(javaPath()) + hostWords(SLEEPING_HOST_MAIN_CLASS))
                    .redirectError(stderrFile.toFile())
                    .start()
            val host = HostProcess(process, cdbHome, HostOutputs(stderrFile, stdoutFile = null))
            runCatching { awaitReady(process) }.onFailure { host.close() }.getOrThrow()
            return host
        }

        // A JVM answers attach only once it is up, which on a slow machine is well after start(); attaching earlier
        // fails on Windows with "jvm.dll not loaded by target process".
        private fun awaitReady(process: Process) {
            val reader = process.inputStream.bufferedReader(StandardCharsets.UTF_8)
            val firstLine = CompletableFuture.supplyAsync { reader.readLine() }
            val line = firstLine.get(AWAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            check(line == SleepingHost.READY_LINE) { "The sleeping host printed \"$line\" instead of being ready" }
        }

        private fun agentWords(cdbHome: Path): List<String> =
            listOf(
                javaPath(),
                "-javaagent:${System.getProperty("cdb.agentJar")}",
                "-D${AgentProperties.HOME}=$cdbHome",
            )

        private fun hostWords(mainClass: String): List<String> =
            listOf(
                "-Djava.awt.headless=true",
                "-Dstdout.encoding=UTF-8",
                "-Dstderr.encoding=UTF-8",
                "-cp",
                System.getProperty("cdb.hostClasses"),
                mainClass,
            )

        private fun javaPath(): String = Path.of(System.getProperty("java.home"), "bin", "java").toString()
    }
}
