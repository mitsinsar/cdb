package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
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
                            false,
                            null,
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
                    environment = EnvironmentSettings.NONE,
                ),
            workingDirectory = Path.of("/home/me/app"),
            until = Until.AGENT,
            log = Path.of("app.log"),
        )

    private fun recordOf(inputs: LaunchInputs): LaunchRecord =
        LaunchRecord(
            "launch-1",
            "App",
            1L,
            "2026-12-01T10:00:00Z",
            inputs.workingDirectory.toString(),
            null,
            recordedArgumentsOf(inputs),
        )

    @Test
    fun `keeps env keys and drops their values`() {
        val recorded = recordedArgumentsOf(everything)

        assertEquals(listOf("API_URL", "MODE"), recorded.envKeys)
        assertFalse(recorded.toString().contains("secret.example"))
    }

    @Test
    fun `round trips launch inputs through a record`() {
        val record = recordOf(everything)

        val rebuilt = launchInputsOf(record, everything.requested.env)

        assertEquals(RebuiltLaunch.Rebuilt(everything), rebuilt)
    }

    @Test
    fun `round trips a gradle launch through the record`() {
        val gradleTarget =
            TargetFlags(null, null, null, listOf("--fast"), null, emptyList(), true, "hotRun", listOf("--offline"))
        val inputs = everything.copy(requested = everything.requested.copy(target = gradleTarget))

        val rebuilt = launchInputsOf(recordOf(inputs), inputs.requested.env)

        assertEquals(RebuiltLaunch.Rebuilt(inputs), rebuilt)
    }

    @Test
    fun `keeps the environment through a record`() {
        val environment = EnvironmentSettings(locale = "de-DE", timeZone = "Asia/Tokyo", scale = "3")
        val inputs = everything.copy(requested = everything.requested.copy(environment = environment))

        val rebuilt = launchInputsOf(recordOf(inputs), inputs.requested.env)

        assertEquals(RebuiltLaunch.Rebuilt(inputs), rebuilt)
    }

    @Test
    fun `reports a stored readiness it does not know`() {
        val record = recordOf(everything)
        val stored = record.copy(launch = record.launch.copy(until = "soon"))

        val rebuilt = launchInputsOf(stored, emptyMap())

        assertEquals(RebuiltLaunch.Unreadable(LaunchText.unknownStoredValue("until", "soon")), rebuilt)
    }

    @Test
    fun `reports a stored injection it does not know`() {
        val record = recordOf(everything)
        val stored = record.copy(launch = record.launch.copy(inject = "magic"))

        val rebuilt = launchInputsOf(stored, emptyMap())

        assertEquals(RebuiltLaunch.Unreadable(LaunchText.unknownStoredValue("inject", "magic")), rebuilt)
    }

    @Test
    fun `stores the names the flags accept`() {
        val recorded = recordedArgumentsOf(everything)

        assertEquals("env", recorded.inject)
        assertEquals("agent", recorded.until)
        assertEquals(setOf("javaagent", "env"), INJECT_NAMES.keys)
        assertEquals(setOf("agent", "window"), UNTIL_NAMES.keys)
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

    private fun bundleInputs(
        temp: Path,
        word: String,
    ): LaunchInputs {
        val target = everything.requested.target.copy(jar = null, classpath = null, main = null, java = null)
        val requested =
            everything.requested.copy(
                target = target.copy(command = listOf(word), args = listOf("--fast")),
                isCopied = true,
                isOwnRuntime = true,
            )
        return everything.copy(requested = requested, workingDirectory = temp)
    }

    @Test
    fun `round trips a bundle launch through the record`(
        @TempDir temp: Path,
    ) {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val inputs = bundleInputs(temp, bundle.toString())

        val rebuilt = launchInputsOf(recordOf(inputs), inputs.requested.env)

        assertEquals(RebuiltLaunch.Rebuilt(inputs), rebuilt)
    }

    @Test
    fun `records a bundle given as a relative path as an absolute path`(
        @TempDir temp: Path,
    ) {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val inputs = bundleInputs(temp, bundle.fileName.toString())

        val recorded = recordedArgumentsOf(inputs)

        assertEquals(bundle.toString(), recorded.bundle)
        assertEquals(emptyList<String>(), recorded.command)
        assertEquals(true, recorded.copy)
        assertEquals(true, recorded.ownRuntime)
    }

    @Test
    fun `records the bundle for a path inside the bundle`(
        @TempDir temp: Path,
    ) {
        val bundle = writeSampleBundle(temp, appJavaVersion = "17")
        val inside = bundle.resolve("Contents/MacOS/$SAMPLE_BUNDLE_NAME")

        val recorded = recordedArgumentsOf(bundleInputs(temp, inside.toString()))

        assertEquals(bundle.toString(), recorded.bundle)
    }

    @Test
    fun `records no bundle for a java command`(
        @TempDir temp: Path,
    ) {
        writeSampleBundle(temp, appJavaVersion = "17")

        val recorded = recordedArgumentsOf(bundleInputs(temp, "java"))

        assertEquals(null, recorded.bundle)
        assertEquals(listOf("java"), recorded.command)
    }
}
