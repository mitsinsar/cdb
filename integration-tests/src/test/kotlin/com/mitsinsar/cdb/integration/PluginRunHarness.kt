package com.mitsinsar.cdb.integration

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.UnexpectedBuildFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.fail
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val CDB_HOME_VARIABLE = "CDB_HOME"
private const val BUILD_THREAD_NAME = "plugin-run-build"

fun pluginRunner(
    projectDirectory: Path,
    cdbHome: Path,
    taskName: String,
): GradleRunner =
    GradleRunner
        .create()
        .withProjectDir(projectDirectory.toFile())
        .withEnvironment(System.getenv() + (CDB_HOME_VARIABLE to cdbHome.toString()))
        .withArguments(taskName, "--offline")

fun runAndKillSample(
    runner: GradleRunner,
    cdbHome: Path,
) {
    withLaunchCleanup(cdbHome) {
        val build = startBuild(runner)
        try {
            val app =
                awaitValue(STARTUP_TIMEOUT_MS) { liveApps(cdbHome).singleOrNull() }
                    ?: fail("No app registered under $cdbHome. Gradle output:\n${build.output()}")

            assertTrue(awaitDumpContaining(cdbHome, INCREMENT_BUTTON_NAME), "No $INCREMENT_BUTTON_NAME in the dump")
            val kill = runCli(cdbHome, listOf("kill", "-a", app.pid.toString(), "--json"))
            assertEquals(0, kill.statusCode, "Stdout: ${kill.stdout}\nStderr: ${kill.stderr}")
        } finally {
            build.thread.join(STARTUP_TIMEOUT_MS)
        }
        assertFalse(build.thread.isAlive, "The Gradle build is still running")
    }
}

private fun awaitDumpContaining(
    cdbHome: Path,
    text: String,
): Boolean = awaitCondition(STARTUP_TIMEOUT_MS) { runCli(cdbHome, listOf("dump", "--compact")).stdout.contains(text) }

private fun startBuild(runner: GradleRunner): RunningBuild {
    val output = AtomicReference("The Gradle build has not finished")
    val buildThread =
        thread(name = BUILD_THREAD_NAME, isDaemon = true) {
            output.set(runToOutput(runner))
        }
    return RunningBuild(buildThread, output)
}

private fun runToOutput(runner: GradleRunner): String =
    try {
        runner.run().output
    } catch (failure: UnexpectedBuildFailure) {
        failure.buildResult.output
    }

private class RunningBuild(
    val thread: Thread,
    private val output: AtomicReference<String>,
) {
    fun output(): String = output.get()
}
