package com.mitsinsar.cdb.cli.attach

import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val SLEEPING_MAIN = "com.mitsinsar.cdb.cli.attach.SleepingJvmKt"
private const val STOP_TIMEOUT_MS = 10_000L

internal class SleepingJvmProcess private constructor(
    private val process: Process,
) : AutoCloseable {
    val pid: Long get() = process.pid()

    override fun close() {
        process.destroyForcibly()
        process.waitFor(STOP_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    companion object {
        fun start(jvmArguments: List<String> = emptyList()): SleepingJvmProcess {
            val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
            val command =
                listOf(java, "-Djava.awt.headless=true") + jvmArguments +
                    listOf("-cp", System.getProperty("cdb.testClasses"), SLEEPING_MAIN)
            val process =
                ProcessBuilder(command)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
            return SleepingJvmProcess(process)
        }
    }
}
