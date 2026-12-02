package dev.cdb.integration

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.UnexpectedBuildFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.fail
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.File
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

private const val INCREMENT_BUTTON_NAME = "Increment"
private const val RUN_TASK_NAME = "run"
private const val CDB_HOME_VARIABLE = "CDB_HOME"
private const val BUILD_THREAD_NAME = "plugin-run-build"

class PluginRunTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `loads the agent into a sample run through the plugin`(
        sample: SampleAppBuild,
        @TempDir projectDirectory: Path,
        @TempDir cdbHome: Path,
    ) {
        PluginRunBuild.write(projectDirectory, sample)

        runAndKillSample(projectDirectory, cdbHome, RUN_TASK_NAME)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `adds the agent to a listed task`(
        sample: SampleAppBuild,
        @TempDir projectDirectory: Path,
        @TempDir cdbHome: Path,
    ) {
        PluginRunBuild.writeWithListedDemoTask(projectDirectory, sample)

        runAndKillSample(projectDirectory, cdbHome, DEMO_TASK_NAME)
    }

    private fun runAndKillSample(
        projectDirectory: Path,
        cdbHome: Path,
        taskName: String,
    ) {
        withLaunchCleanup(cdbHome) {
            val build = startBuild(projectDirectory, cdbHome, taskName)
            try {
                val app =
                    awaitValue(STARTUP_TIMEOUT_MS) { liveApps(cdbHome).singleOrNull() }
                        ?: fail("No app registered under $cdbHome. Gradle output:\n${build.output()}")

                assertTrue(awaitDumpContaining(cdbHome, INCREMENT_BUTTON_NAME), "No $INCREMENT_BUTTON_NAME in the dump")
                assertEquals(0, runCli(cdbHome, listOf("kill", "-a", app.pid.toString())).statusCode)
            } finally {
                build.thread.join(STARTUP_TIMEOUT_MS)
            }
            assertFalse(build.thread.isAlive, "The Gradle build is still running")
        }
    }

    private fun awaitDumpContaining(
        cdbHome: Path,
        text: String,
    ): Boolean =
        awaitCondition(STARTUP_TIMEOUT_MS) { runCli(cdbHome, listOf("dump", "--compact")).stdout.contains(text) }

    private fun startBuild(
        projectDirectory: Path,
        cdbHome: Path,
        taskName: String,
    ): RunningBuild {
        val runner =
            GradleRunner
                .create()
                .withProjectDir(projectDirectory.toFile())
                .withPluginClasspath(listOf(File(System.getProperty("cdb.pluginJar"))))
                .withEnvironment(System.getenv() + (CDB_HOME_VARIABLE to cdbHome.toString()))
                .withArguments(taskName, "--offline")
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
}
