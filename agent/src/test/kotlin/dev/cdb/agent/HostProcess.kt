package dev.cdb.agent

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.discovery.AgentProperties
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileCodec
import dev.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val HOST_MAIN_CLASS = "dev.cdb.agent.SleepingHost"

class HostProcess private constructor(
    private val process: Process,
    private val cdbHome: Path,
    private val stderrFile: Path,
) : AutoCloseable {
    val pid: Long get() = process.pid()

    val portFilePath: Path get() = PortFileLocation.pathFor(cdbHome, process.pid())

    fun awaitPortFile(): PortFile {
        val hasPortFile = awaitCondition { Files.exists(portFilePath) }
        check(hasPortFile) { "No port file at $portFilePath. Stderr: ${readStderr()}" }
        val decoded = PortFileCodec.decode(Files.readString(portFilePath))
        check(decoded is DecodeResult.Decoded) { "Unreadable port file: $decoded" }
        return decoded.value
    }

    fun awaitStderrContaining(text: String): Boolean = awaitCondition { readStderr().contains(text) }

    fun awaitAliveFor(milliseconds: Long): Boolean = !process.waitFor(milliseconds, TimeUnit.MILLISECONDS)

    fun stop(): Boolean {
        process.destroy()
        return process.waitFor(AWAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    override fun close() {
        process.destroyForcibly()
        process.waitFor(AWAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    private fun readStderr(): String = if (Files.exists(stderrFile)) Files.readString(stderrFile) else ""

    companion object {
        fun start(
            cdbHome: Path,
            stderrFile: Path,
        ): HostProcess {
            val process =
                ProcessBuilder(hostCommand(cdbHome))
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(stderrFile.toFile())
                    .start()
            return HostProcess(process, cdbHome, stderrFile)
        }

        fun startWithoutAgent(
            cdbHome: Path,
            stderrFile: Path,
        ): HostProcess {
            val process =
                ProcessBuilder(hostWords())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(stderrFile.toFile())
                    .start()
            return HostProcess(process, cdbHome, stderrFile)
        }

        private fun hostCommand(cdbHome: Path): List<String> =
            listOf(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-javaagent:${System.getProperty("cdb.agentJar")}",
                "-D${AgentProperties.HOME}=$cdbHome",
            ) + hostWords().drop(1)

        private fun hostWords(): List<String> =
            listOf(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djava.awt.headless=true",
                "-cp",
                System.getProperty("cdb.hostClasses"),
                HOST_MAIN_CLASS,
            )
    }
}
