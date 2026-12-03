package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val BAD_USAGE_EXIT_CODE = 2
private const val PACKAGED_APP_NAME = "CdbSample"
private const val DISTRIBUTABLE_APPS_PROPERTY = "cdb.sampleDistributableApps"
private const val MODULES_WITHOUT_INSTRUMENT = "java.base java.desktop"

class CliLaunchOwnRuntimeTest {
    private val agentJar = System.getProperty("cdb.agentJar")
    private val packagedApp: Path by lazy {
        val apps = Path.of(System.getProperty(DISTRIBUTABLE_APPS_PROPERTY))
        Files.list(apps).use { entries -> entries.toList().single() }
    }

    @Test
    fun `launches a packaged app on its own runtime`(
        @TempDir cdbHome: Path,
    ) {
        withPackagedAppCleanup(cdbHome) {
            val launched = launchOwnRuntime(cdbHome, packagedApp)
            val devices = runCli(cdbHome, listOf("devices"))
            val tapped = runCli(cdbHome, listOf("tap", "Increment"))
            val killed = runCli(cdbHome, listOf("kill"))

            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertTrue(devices.stdout.contains(PACKAGED_APP_NAME), "Devices: ${devices.stdout}")
            assertEquals(0, tapped.statusCode, "Stderr: ${tapped.stderr}")
            assertEquals(0, killed.statusCode, "Stderr: ${killed.stderr}")
            assertEquals(emptyList<ProcessHandle>(), processesMentioning(packagedApp.toString()))
        }
    }

    @Test
    fun `restarts a packaged app on its own runtime`(
        @TempDir cdbHome: Path,
    ) {
        withPackagedAppCleanup(cdbHome) {
            launchOwnRuntime(cdbHome, packagedApp)
            val firstPid = liveApps(cdbHome).single().pid

            val restarted = runCli(cdbHome, listOf("restart"))
            val tapped = runCli(cdbHome, listOf("tap", "Increment"))

            assertEquals(0, restarted.statusCode, "Stderr: ${restarted.stderr}")
            assertNotEquals(firstPid, liveApps(cdbHome).single().pid)
            assertEquals(0, tapped.statusCode, "Stderr: ${tapped.stderr}")
        }
    }

    @Test
    fun `refuses own runtime when the runtime lacks java instrument`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
    ) {
        val bundle = TestBundle.writeWithModules(apps, availableSampleApps().first(), MODULES_WITHOUT_INSTRUMENT)

        val launched = withLaunchCleanup(cdbHome) { launchOwnRuntime(cdbHome, bundle) }

        assertEquals(BAD_USAGE_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains("has no java.instrument"), "Stderr: ${launched.stderr}")
        assertEquals(emptyList<Any>(), liveApps(cdbHome))
    }

    private fun <T> withPackagedAppCleanup(
        cdbHome: Path,
        use: () -> T,
    ): T =
        try {
            withLaunchCleanup(cdbHome, use)
        } finally {
            stopProcesses(processesMentioning(packagedApp.toString()))
        }

    private fun launchOwnRuntime(
        cdbHome: Path,
        bundle: Path,
    ): CliktCommandTestResult =
        runCli(cdbHome, listOf("launch", "--agent", agentJar, "--own-runtime", bundle.toString()))
}
