package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class RecordLaunchTest {
    @TempDir
    lateinit var home: Path

    private val inputs =
        LaunchInputs(
            requested =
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
                    environment = EnvironmentSettings.NONE,
                ),
            workingDirectory = Path.of("/home/me/app"),
            until = Until.WINDOW,
            log = null,
        )
    private val logFile = Path.of("/logs/launch-1.log")
    private val app = LaunchedApp(samplePortFile(pid = 4812, name = "Notes"), "launch-1", logFile)

    @Test
    fun `writes a record for a ready launch`() {
        val store = LaunchRecordStore(home, {})

        val warning = recordLaunch(store, inputs, app)

        assertNull(warning)
        val record = store.list().singleOrNull()
        assertEquals("Notes", record?.name)
        assertEquals(4812L, record?.pid)
        assertEquals(logFile.toString(), record?.logFile)
    }

    @Test
    fun `returns a warning when the record cannot be written`() {
        val blocked = Files.createFile(home.resolve("not-a-folder"))

        val warning = recordLaunch(LaunchRecordStore(blocked, {}), inputs, app)

        assertTrue(warning?.startsWith("Could not save how Notes was launched (") == true, "Warning: $warning")
    }
}
