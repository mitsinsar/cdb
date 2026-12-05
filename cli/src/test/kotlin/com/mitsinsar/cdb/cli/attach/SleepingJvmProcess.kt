package com.mitsinsar.cdb.cli.attach

import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

private const val SLEEPING_MAIN = "com.mitsinsar.cdb.cli.attach.SleepingJvmKt"
private const val STOP_TIMEOUT_MS = 10_000L
private const val READY_TIMEOUT_MS = 30_000L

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
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
            val jvm = SleepingJvmProcess(process)
            runCatching { awaitReady(jvm) }.onFailure { jvm.close() }.getOrThrow()
            return jvm
        }

        // The JVM is listed and answers attach only once it is up, which on a slow machine is well after start().
        private fun awaitReady(jvm: SleepingJvmProcess) {
            val firstLine = CompletableFuture.supplyAsync { jvm.process.inputReader().readLine() }
            val line = firstLine.get(READY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            check(line == SLEEPING_JVM_READY_LINE) { "The sleeping JVM printed \"$line\" instead of being ready" }
        }
    }
}
