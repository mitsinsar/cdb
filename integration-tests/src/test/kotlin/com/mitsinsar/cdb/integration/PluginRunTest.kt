package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.File
import java.nio.file.Path

private const val RUN_TASK_NAME = "run"

class PluginRunTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `loads the agent into a sample run through the plugin`(
        sample: SampleAppBuild,
        @TempDir projectDirectory: Path,
        @TempDir cdbHome: Path,
    ) {
        PluginRunBuild.write(projectDirectory, sample)

        runAndKillSample(runnerWithPluginJar(projectDirectory, cdbHome, RUN_TASK_NAME), cdbHome)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `adds the agent to a listed task`(
        sample: SampleAppBuild,
        @TempDir projectDirectory: Path,
        @TempDir cdbHome: Path,
    ) {
        PluginRunBuild.writeWithListedDemoTask(projectDirectory, sample)

        runAndKillSample(runnerWithPluginJar(projectDirectory, cdbHome, DEMO_TASK_NAME), cdbHome)
    }

    private fun runnerWithPluginJar(
        projectDirectory: Path,
        cdbHome: Path,
        taskName: String,
    ) = pluginRunner(projectDirectory, cdbHome, taskName)
        .withPluginClasspath(listOf(File(System.getProperty("cdb.pluginJar"))))
}
