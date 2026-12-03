package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.environment.EnvironmentChoice
import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.environment.GivenEnvironment
import com.mitsinsar.cdb.cli.environment.MAC_OS
import com.mitsinsar.cdb.cli.launch.RequestedLaunch
import com.mitsinsar.cdb.cli.launch.TargetFlags
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class RestartEnvironmentTest {
    private val recordedEnvironment = EnvironmentSettings(locale = "de-DE", timeZone = "Asia/Tokyo", scale = "3")
    private val recorded =
        RequestedLaunch(
            target =
                TargetFlags(
                    Path.of("app.jar"),
                    null,
                    null,
                    emptyList(),
                    null,
                    emptyList(),
                    false,
                    null,
                    emptyList(),
                ),
            jvmArgs = emptyList(),
            env = emptyMap(),
            unsetEnv = emptyList(),
            cwd = null,
            name = null,
            dataDir = null,
            agent = null,
            inject = null,
            environment = recordedEnvironment,
        )
    private val nothingGiven = GivenEnvironment.NONE

    @Test
    fun `keeps a recorded setting when no flag is given`() {
        val choice = restartEnvironment(recorded, nothingGiven, MAC_OS)

        assertEquals(EnvironmentChoice.Chosen(recordedEnvironment), choice)
    }

    @Test
    fun `replaces a recorded setting`() {
        val choice = restartEnvironment(recorded, nothingGiven.copy(locale = "fr-FR"), MAC_OS)

        assertEquals(EnvironmentChoice.Chosen(recordedEnvironment.copy(locale = "fr-FR")), choice)
    }

    @Test
    fun `drops a recorded setting given system`() {
        val choice = restartEnvironment(recorded, nothingGiven.copy(scale = "system"), MAC_OS)

        assertEquals(EnvironmentChoice.Chosen(recordedEnvironment.copy(scale = null)), choice)
    }

    @Test
    fun `says to relaunch when the recorded jvm arguments also set the setting`() {
        val withTimeZoneArg =
            recorded.copy(
                jvmArgs = listOf("-Duser.timezone=UTC"),
                environment = EnvironmentSettings.NONE,
            )

        val choice = restartEnvironment(withTimeZoneArg, nothingGiven.copy(timeZone = "Europe/Berlin"), MAC_OS)

        val expected =
            "Give the time zone once: --time-zone, or --jvm-arg -Duser.timezone=…, not both. " +
                "The app was launched with --jvm-arg -Duser.timezone=UTC; relaunch it with cdb launch to change it."
        assertEquals(expected, (choice as EnvironmentChoice.Refused).message)
    }
}
