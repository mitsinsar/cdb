package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.gradle.GradleTask
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class LaunchTimeoutTest {
    @Test
    fun `waits five minutes by default for a gradle target`() {
        val target =
            LaunchTarget.Gradle(
                wrapper = Path.of("/work/gradlew"),
                pluginJar = Path.of("/opt/cdb/plugin/cdb-gradle-plugin.jar"),
                projectFolder = Path.of("/work/app"),
                task = GradleTask(null, "run"),
                gradleArgs = emptyList(),
                appArgs = emptyList(),
            )

        assertEquals(300_000L, defaultLaunchTimeoutMs(target))
    }

    @Test
    fun `waits thirty seconds by default for a jar`() {
        val target = LaunchTarget.Jar(Path.of("app.jar"), emptyList())

        assertEquals(30_000L, defaultLaunchTimeoutMs(target))
    }
}
