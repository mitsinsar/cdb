package com.mitsinsar.cdb.cli.launch.gradle

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class GradleInitScriptTest {
    private val bareTask = GradleTask(projectPath = null, name = "run")

    private val baseSettings =
        GradleInitSettings(
            pluginJar = Path.of("/tmp/cdb-gradle-plugin.jar"),
            task = bareTask,
            launchJvmArgs = emptyList(),
            appArgs = emptyList(),
            environment = emptyMap(),
        )

    @Test
    fun `embeds the plugin jar path as an escaped literal`() {
        val jar = Path.of("/tmp/it's here/cdb-gradle-plugin.jar")
        val script = gradleInitScriptText(baseSettings.copy(pluginJar = jar))

        assertTrue(script.contains("'/tmp/it\\'s here/cdb-gradle-plugin.jar'"))
    }

    @Test
    fun `escapes backslashes in windows paths`() {
        val script = gradleInitScriptText(baseSettings.copy(pluginJar = Path.of("C:\\cdb\\plugin.jar")))

        assertTrue(script.contains("'C:\\\\cdb\\\\plugin.jar'"))
    }

    @Test
    fun `lists every launch jvm argument and app argument`() {
        val script =
            gradleInitScriptText(
                baseSettings.copy(launchJvmArgs = listOf("-Dfirst=1", "-Xmx2g"), appArgs = listOf("--flag", "it's")),
            )

        assertTrue(script.contains("['-Dfirst=1', '-Xmx2g']"))
        assertTrue(script.contains("['--flag', 'it\\'s']"))
    }

    @Test
    fun `marks removed environment variables for removal`() {
        val script = gradleInitScriptText(baseSettings.copy(environment = mapOf("KEEP" to "yes", "DROP" to null)))

        assertTrue(script.contains("['KEEP': 'yes', 'DROP': null]"))
    }

    @Test
    fun `restricts to the project path when the task has one`() {
        val script = gradleInitScriptText(baseSettings.copy(task = GradleTask(":desktopApp", "run")))

        assertTrue(script.contains("def cdbProjectPath = ':desktopApp'"))
    }

    @Test
    fun `accepts any project when the task has no project path`() {
        val script = gradleInitScriptText(baseSettings)

        assertTrue(script.contains("def cdbProjectPath = null"))
        assertFalse(script.contains("':desktopApp'"))
    }

    @Test
    fun `embeds the failure texts with the task name`() {
        val script = gradleInitScriptText(baseSettings.copy(task = GradleTask(null, "runDev")))

        assertTrue(script.contains(GradleLaunchText.noJavaExecTask("runDev")))
        assertTrue(script.contains(GradleLaunchText.pluginDoesNotListTask("runDev")))
    }

    @Test
    fun `runs only in the root build`() {
        val script = gradleInitScriptText(baseSettings)

        assertTrue(script.contains("if (gradle.parent == null) {"))
    }
}
