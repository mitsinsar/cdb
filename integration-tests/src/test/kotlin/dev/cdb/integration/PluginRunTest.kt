package dev.cdb.integration

import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.File
import java.nio.file.Path
import kotlin.concurrent.thread

private const val INCREMENT_BUTTON_NAME = "Increment"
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
        withLaunchCleanup(cdbHome) {
            val build = startBuild(projectDirectory, cdbHome)
            try {
                val app = awaitValue(STARTUP_TIMEOUT_MS) { liveApps(cdbHome).singleOrNull() }
                assertTrue(app != null, "No app registered under $cdbHome")

                assertTrue(awaitDumpContaining(cdbHome, INCREMENT_BUTTON_NAME), "No $INCREMENT_BUTTON_NAME in the dump")
                assertEquals(0, runCli(cdbHome, listOf("kill", "-a", app!!.pid.toString())).statusCode)
            } finally {
                build.join(STARTUP_TIMEOUT_MS)
            }
            assertFalse(build.isAlive, "The Gradle build is still running")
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
    ): Thread {
        val runner =
            GradleRunner
                .create()
                .withProjectDir(projectDirectory.toFile())
                .withPluginClasspath(listOf(File(System.getProperty("cdb.pluginJar"))))
                .withEnvironment(System.getenv() + (CDB_HOME_VARIABLE to cdbHome.toString()))
                .withArguments("run", "--offline")
        return thread(name = BUILD_THREAD_NAME, isDaemon = true) { runCatching { runner.run() } }
    }
}
