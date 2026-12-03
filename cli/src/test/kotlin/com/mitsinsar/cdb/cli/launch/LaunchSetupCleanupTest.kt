package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.AppBundle
import com.mitsinsar.cdb.cli.launch.bundle.BundleCopy
import com.mitsinsar.cdb.cli.launch.bundle.BundleFolders
import com.mitsinsar.cdb.cli.launch.bundle.LaunchConfig
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class LaunchSetupCleanupTest {
    @TempDir
    lateinit var temp: Path

    @Test
    fun `deletes the copy when nothing is left running`() {
        val copy = existingCopy()

        discardSetupAfter(runningFrom(copy), Cleanup.NOTHING_LEFT)

        assertFalse(Files.exists(copy.destination))
    }

    @Test
    fun `deletes the copy when the app was stopped`() {
        val copy = existingCopy()

        discardSetupAfter(runningFrom(copy), Cleanup.STOPPED)

        assertFalse(Files.exists(copy.destination))
    }

    @Test
    fun `keeps the copy while its app is still running`() {
        val copy = existingCopy()

        discardSetupAfter(runningFrom(copy), Cleanup.STILL_RUNNING)

        assertTrue(Files.isDirectory(copy.destination))
    }

    @Test
    fun `keeps the copy when the app was left running`() {
        val copy = existingCopy()

        discardSetupAfter(runningFrom(copy), Cleanup.KEPT)

        assertTrue(Files.isDirectory(copy.destination))
    }

    @Test
    fun `deletes the init script even when the app is still running`() {
        val script = Files.writeString(temp.resolve("init.gradle"), "")
        val running = runningFrom(existingCopy()).copy(initScript = script)

        discardSetupAfter(running, Cleanup.STILL_RUNNING)

        assertFalse(Files.exists(script))
    }

    private fun existingCopy(): BundleCopy {
        val destination = Files.createDirectories(temp.resolve("home/copies/launch-1"))
        Files.writeString(destination.resolve("app.jar"), "")
        return BundleCopy(temp.resolve("source"), destination)
    }

    private fun runningFrom(copy: BundleCopy): RunningLaunch {
        val started = StartedLaunch(RunningProcess(), "launch-1")
        return RunningLaunch(bundleTargetWith(copy), started, logFile = null, tee = null, initScript = null)
    }

    private fun bundleTargetWith(copy: BundleCopy): LaunchTarget.Bundle {
        val folders = BundleFolders(copy.source, temp, temp)
        val bundle = AppBundle(temp, "My App", temp.resolve("My App.cfg"), temp.resolve("My App"), null, folders)
        val config = LaunchConfig(emptyList(), "com.example.MainKt", emptyList(), emptyList())
        return LaunchTarget.Bundle(bundle, config, null, BundleMode.JDK, emptyList(), copy)
    }
}
