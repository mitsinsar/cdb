package dev.cdb.cli.launch

import dev.cdb.cli.launchrecord.LaunchRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.nio.file.Path

class LaunchRecordMappingTest {
    private val everything =
        LaunchInputs(
            requested =
                RequestedLaunch(
                    target =
                        TargetFlags(
                            Path.of("build/app.jar"),
                            "lib/*",
                            "app.Main",
                            listOf("--fast"),
                            "/jdk/bin/java",
                            emptyList(),
                        ),
                    jvmArgs = listOf("-Xmx1g"),
                    env = mapOf("API_URL" to "https://secret.example", "MODE" to "dev"),
                    unsetEnv = listOf("DEBUG"),
                    cwd = Path.of("work"),
                    name = "Mine",
                    dataDir = Path.of("data"),
                    agent = Path.of("agent.jar"),
                    inject = Inject.ENV,
                ),
            workingDirectory = Path.of("/home/me/app"),
            until = Until.AGENT,
            log = Path.of("app.log"),
        )

    private fun recordOf(inputs: LaunchInputs): LaunchRecord =
        LaunchRecord("launch-1", "App", 1L, "2026-12-01T10:00:00Z", "/home/me/app", null, recordedArgumentsOf(inputs))

    @Test
    fun `keeps env keys and drops their values`() {
        val recorded = recordedArgumentsOf(everything)

        assertEquals(listOf("API_URL", "MODE"), recorded.envKeys)
        assertFalse(recorded.toString().contains("secret.example"))
    }

    @Test
    fun `round trips launch inputs through a record`() {
        val record = recordOf(everything)

        val inputs = launchInputsOf(record, everything.requested.env)

        assertEquals(everything, inputs)
    }

    @Test
    fun `keeps relative paths as given`() {
        val recorded = recordedArgumentsOf(everything)

        assertEquals("build/app.jar", recorded.jar)
        assertEquals("work", recorded.cwd)
        assertEquals("data", recorded.dataDir)
        assertEquals("agent.jar", recorded.agent)
        assertEquals("app.log", recorded.log)
    }
}
