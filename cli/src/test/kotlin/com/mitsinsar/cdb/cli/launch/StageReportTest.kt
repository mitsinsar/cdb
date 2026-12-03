package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.gradle.GradleTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class StageReportTest {
    private val logFile = Path.of("/home/me/.cdb/logs/abc123.log")
    private val gradleTarget =
        LaunchTarget.Gradle(
            wrapper = Path.of("/work/gradlew"),
            pluginJar = Path.of("/opt/cdb/plugin/cdb-gradle-plugin.jar"),
            projectFolder = Path.of("/work"),
            task = GradleTask(null, "run"),
            gradleArgs = emptyList(),
            appArgs = emptyList(),
        )

    @Test
    fun `says gradle is building with the log while a gradle launch starts`() {
        val message = stageMessage(StageReport(LaunchStage.PROCESS_STARTED, gradleTarget, logFile))

        assertEquals("Building and starting the app with Gradle… Log: /home/me/.cdb/logs/abc123.log", message)
    }

    @Test
    fun `says it waits for the agent once a gradle launch is past the build`() {
        val message = stageMessage(StageReport(LaunchStage.AGENT_UP, gradleTarget, logFile))

        assertEquals(LaunchOutcomeText.waitingFor(LaunchStage.AGENT_UP), message)
    }

    @Test
    fun `says it waits for the app while a jar launch starts`() {
        val jar = LaunchTarget.Jar(Path.of("app.jar"), emptyList())

        val message = stageMessage(StageReport(LaunchStage.PROCESS_STARTED, jar, logFile))

        assertEquals(LaunchOutcomeText.waitingFor(LaunchStage.PROCESS_STARTED), message)
    }
}
