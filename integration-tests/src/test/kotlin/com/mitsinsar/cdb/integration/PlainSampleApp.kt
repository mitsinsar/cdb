package com.mitsinsar.cdb.integration

import java.nio.file.Path

// The JDK's JVM listing runs before the attach timeout starts and took about 7 s on a loaded machine. Leaving it
// this much of McpProcess's answer timeout means an attach that runs out of time still answers the MCP call.
private const val JVM_LISTING_ALLOWANCE_MS = 30_000L
const val ATTACH_TIMEOUT_MS = MCP_ANSWER_TIMEOUT_MS - JVM_LISTING_ALLOWANCE_MS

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
        deleteSampleOutputsOnceReleased(folder)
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
