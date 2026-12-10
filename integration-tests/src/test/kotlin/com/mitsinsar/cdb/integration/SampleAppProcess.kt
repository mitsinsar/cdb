@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.AgentClient
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.readTimeoutOf
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import java.nio.file.Files
import java.nio.file.Path

private const val OUTPUT_LINE_TIMEOUT_MS = 10_000L
private const val SHOWN_OUTPUT_CHARACTERS = 4_000

data class SampleAppOptions(
    val systemProperties: Map<String, String> = emptyMap(),
    val jvmArguments: List<String> = emptyList(),
)

class SampleAppProcess private constructor(
    private val process: Process,
    private val cdbHome: Path,
    val portFile: PortFile,
) : AutoCloseable {
    val client: AgentClient = AgentClient(portFile)
    val stdoutFile: Path = cdbHome.resolve(SAMPLE_STDOUT_FILE_NAME)

    fun sendWithReadAllowance(command: Command): ClientResult = client.send(command, readTimeoutOf(command))

    fun awaitReady() {
        awaitSampleReady(process, stdoutFile, cdbHome.resolve(SAMPLE_STDERR_FILE_NAME))
    }

    fun awaitOutputLine(lineStart: String): String? =
        awaitValue(OUTPUT_LINE_TIMEOUT_MS, keepWaiting = process::isAlive) { readOutputLine(lineStart) }

    fun describeState(): String {
        if (!process.isAlive) {
            return "The sample exited with ${process.exitValue()}. Its output ends with:\n${outputTail()}"
        }
        return "The sample's event dispatch thread:\n${eventThreadStackOf(process.pid())}"
    }

    // A JVM that crashes prints its fatal error report to standard output.
    private fun outputTail(): String {
        if (!Files.exists(stdoutFile)) return ""
        return Files.readString(stdoutFile).takeLast(SHOWN_OUTPUT_CHARACTERS)
    }

    fun errorOutput(): String {
        val stderrFile = cdbHome.resolve(SAMPLE_STDERR_FILE_NAME)
        if (!Files.exists(stderrFile)) return ""
        return Files.readString(stderrFile)
    }

    private fun readOutputLine(lineStart: String): String? {
        if (!Files.exists(stdoutFile)) return null
        return Files.readAllLines(stdoutFile).firstOrNull { line -> line.startsWith(lineStart) }
    }

    override fun close() {
        client.close()
        stopSampleProcess(process)
        deleteSampleOutputsOnceReleased(cdbHome)
    }

    companion object {
        fun start(
            sample: SampleAppBuild,
            cdbHome: Path,
            options: SampleAppOptions = SampleAppOptions(),
        ): SampleAppProcess {
            val process = launch(LaunchCommand(sample, cdbHome, options))
            val portFile = awaitPortFile(process, cdbHome)
            if (portFile == null) {
                stopSampleProcess(process)
                error(
                    "Sample app on $sample wrote no port file. Stderr:\n${readTail(
                        cdbHome.resolve(SAMPLE_STDERR_FILE_NAME),
                    )}",
                )
            }
            return SampleAppProcess(process, cdbHome, portFile)
        }

        private fun launch(command: LaunchCommand): Process =
            ProcessBuilder(command.arguments())
                .redirectOutput(command.cdbHome.resolve(SAMPLE_STDOUT_FILE_NAME).toFile())
                .redirectError(command.cdbHome.resolve(SAMPLE_STDERR_FILE_NAME).toFile())
                .start()

        private fun awaitPortFile(
            process: Process,
            cdbHome: Path,
        ): PortFile? {
            val appDirectory = AppDirectory(cdbHome, ::isProcessAlive, System.err::println)
            return awaitValue(STARTUP_TIMEOUT_MS, keepWaiting = process::isAlive) {
                appDirectory.readLiveApps().firstOrNull { app -> app.pid == process.pid() }
            }
        }
    }

    private data class LaunchCommand(
        val sample: SampleAppBuild,
        val cdbHome: Path,
        val options: SampleAppOptions,
    ) {
        fun arguments(): List<String> =
            listOf(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-javaagent:${System.getProperty("cdb.agentJar")}",
                "-Dcdb.home=$cdbHome",
            ) + hiddenSampleJvmArguments + options.jvmArguments + systemPropertyArguments() +
                listOf("-cp", sample.classpath, SAMPLE_MAIN_CLASS)

        private fun systemPropertyArguments(): List<String> =
            options.systemProperties.map { (name, value) -> "-D$name=$value" }
    }
}
