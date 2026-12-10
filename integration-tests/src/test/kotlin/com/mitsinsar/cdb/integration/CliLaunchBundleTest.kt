package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val BAD_USAGE_EXIT_CODE = 2
private const val NEWER_JAVA_VERSION = "99"
private const val FOLDER_WITH_SPACE = "packaged apps"
private const val RESTART_MARKER = "-Dcdb.test.restarted=yes"

class CliLaunchBundleTest {
    private val sample = availableSampleApps().first()
    private val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
    private val agentJar = System.getProperty("cdb.agentJar")

    @Test
    fun `launches a bundle on the jdk`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
    ) {
        val bundle = TestBundle.write(apps, sample)

        withLaunchCleanup(cdbHome) {
            val launched = launchBundle(cdbHome, bundle)
            val devices = runCli(cdbHome, listOf("devices"))
            val tapped = runCli(cdbHome, listOf("tap", "Increment"))

            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertTrue(devices.stdout.contains(TEST_BUNDLE_NAME), "Devices: ${devices.stdout}")
            assertEquals(0, tapped.statusCode, "Stderr: ${tapped.stderr}")
        }
    }

    @Test
    fun `launches a bundle given its launcher path`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
    ) {
        val bundle = TestBundle.write(apps, sample)
        val launcher = bundle.resolve("Contents/MacOS/$TEST_BUNDLE_NAME")

        withLaunchCleanup(cdbHome) {
            val launched = launchBundle(cdbHome, launcher)

            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertEquals(listOf(TEST_BUNDLE_NAME), liveApps(cdbHome).map { app -> app.name })
        }
    }

    @Test
    fun `launches a bundle whose path has a space`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
    ) {
        val bundle = TestBundle.write(Files.createDirectories(apps.resolve(FOLDER_WITH_SPACE)), sample)

        withLaunchCleanup(cdbHome) {
            val launched = launchBundle(cdbHome, bundle)

            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertEquals(listOf(TEST_BUNDLE_NAME), liveApps(cdbHome).map { app -> app.name })
        }
    }

    @Test
    fun `refuses a bundle built for a newer java`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
    ) {
        val bundle = TestBundle.writeForJava(apps, sample, NEWER_JAVA_VERSION)

        val launched = withLaunchCleanup(cdbHome) { launchBundle(cdbHome, bundle) }

        assertEquals(BAD_USAGE_EXIT_CODE, launched.statusCode, "Stderr: ${launched.stderr}")
        assertTrue(launched.stderr.contains("was built for Java $NEWER_JAVA_VERSION"), "Stderr: ${launched.stderr}")
        assertEquals(emptyList<Any>(), liveApps(cdbHome))
    }

    @Test
    fun `runs from a copy`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
    ) {
        val bundle = TestBundle.write(apps, sample)

        withLaunchCleanup(cdbHome) {
            val launched = launchBundle(cdbHome, bundle, "--copy")

            val copyFolder = Files.list(cdbHome.resolve("copies")).use { folders -> folders.toList().single() }
            assertEquals(0, launched.statusCode, "Stderr: ${launched.stderr}")
            assertTrue(commandLineOf(liveApps(cdbHome).single()).contains(copyFolder.toString()))
            assertTrue(Files.isRegularFile(copyFolder.resolve("$TEST_BUNDLE_NAME.cfg")))
        }
    }

    @Test
    fun `restarts a bundle launch`(
        @TempDir apps: Path,
        @TempDir cdbHome: Path,
        @TempDir elsewhere: Path,
    ) {
        assumeTrue(apps.root == here.root, "The temporary folder is on another drive, so no relative path reaches it")
        val bundle = TestBundle.write(apps, sample)
        val config = bundle.resolve("Contents/app/$TEST_BUNDLE_NAME.cfg")

        withLaunchCleanup(cdbHome) {
            val first = launchBundle(cdbHome, here.relativize(bundle))
            val firstApp = liveApps(cdbHome).single()
            val firstCommandLine = commandLineOf(firstApp)
            Files.writeString(config, Files.readString(config) + "java-options=$RESTART_MARKER\n")
            moveRecordTo(cdbHome, firstApp, elsewhere)

            val restarted = runCli(cdbHome, listOf("restart"))

            assertEquals(0, first.statusCode, "Stderr: ${first.stderr}")
            assertFalse(firstCommandLine.contains(RESTART_MARKER))
            assertEquals(0, restarted.statusCode, "Stderr: ${restarted.stderr}")
            val secondApp = liveApps(cdbHome).single()
            assertNotEquals(firstApp.pid, secondApp.pid)
            assertTrue(commandLineOf(secondApp).contains(RESTART_MARKER), commandLineOf(secondApp))
        }
    }

    private val here: Path = Path.of("").toAbsolutePath()

    private fun moveRecordTo(
        cdbHome: Path,
        app: PortFile,
        folder: Path,
    ) {
        val record = cdbHome.resolve("launches").resolve("${app.launchId}.json")
        val text = Files.readString(record)
        val moved = text.replace(Regex("\"workingDirectory\":\"[^\"]*\""), "\"workingDirectory\":\"$folder\"")
        assertNotEquals(text, moved)
        Files.writeString(record, moved)
    }

    private fun commandLineOf(app: PortFile): String {
        val info = ProcessHandle.of(app.pid).orElseThrow().info()
        return info.arguments().map { arguments -> arguments.joinToString(" ") }.orElse("")
    }

    private fun launchBundle(
        cdbHome: Path,
        path: Path,
        vararg extraFlags: String,
    ): CliktCommandTestResult =
        runCli(cdbHome, listOf("launch", "--agent", agentJar, "--java", java) + extraFlags + path.toString())
}
