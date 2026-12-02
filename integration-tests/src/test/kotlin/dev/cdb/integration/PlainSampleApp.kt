package dev.cdb.integration

import java.nio.file.Path

// Below McpProcess's answer timeout, so an attach that runs out of time still answers the MCP call.
const val ATTACH_TIMEOUT_MS = 45_000L

class PlainSampleApp private constructor(
    private val process: Process,
    private val folder: Path,
) : AutoCloseable {
    val pid: Long get() = process.pid()

    fun awaitReady() {
        awaitSampleReady(process, folder.resolve(SAMPLE_STDOUT_FILE_NAME), folder.resolve(SAMPLE_STDERR_FILE_NAME))
    }

    override fun close() {
        stopSampleProcess(process)
    }

    companion object {
        fun start(
            sample: SampleAppBuild,
            folder: Path,
            jvmArguments: List<String> = emptyList(),
        ): PlainSampleApp {
            val command =
                listOf(Path.of(System.getProperty("java.home"), "bin", "java").toString()) +
                    hiddenSampleJvmArguments + jvmArguments + listOf("-cp", sample.classpath, SAMPLE_MAIN_CLASS)
            val process =
                ProcessBuilder(command)
                    .redirectOutput(folder.resolve(SAMPLE_STDOUT_FILE_NAME).toFile())
                    .redirectError(folder.resolve(SAMPLE_STDERR_FILE_NAME).toFile())
                    .start()
            return PlainSampleApp(process, folder)
        }
    }
}
