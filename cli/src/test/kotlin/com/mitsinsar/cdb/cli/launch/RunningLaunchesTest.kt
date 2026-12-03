package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class RunningLaunchesTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `treats a copy as in use when a live process runs from it`() {
        val copy = home.resolve("copies/launch-1")
        val running = RunningLaunches(allAliveAppDirectory(home)) { listOf("java -cp $copy/app.jar Main") }

        assertTrue(running.copyInUseCheck()(copy))
    }

    @Test
    fun `treats a copy as in use when a live app was started by its launch`() {
        writePortFile(home, samplePortFile(pid = 101, name = "Notes").copy(launchId = "launch-1"))
        val running = RunningLaunches(allAliveAppDirectory(home)) { emptyList() }

        assertTrue(running.copyInUseCheck()(home.resolve("copies/launch-1")))
    }

    @Test
    fun `treats a copy as unused when nothing runs from it`() {
        val running = RunningLaunches(allAliveAppDirectory(home)) { listOf("java -cp elsewhere/app.jar Main") }

        assertFalse(running.copyInUseCheck()(home.resolve("copies/launch-1")))
    }
}
