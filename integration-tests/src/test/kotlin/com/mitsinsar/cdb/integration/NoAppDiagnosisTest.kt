@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val NO_APP_EXIT_CODE = 3
private const val FAILED_LAUNCH_LINE = "exited: see its log"
private const val CRASH_MESSAGE = "crash after launch"
private const val CRASH_AFTER_TRIGGER_SOURCE = """
public class CrashAfterTrigger {
    public static void main(String[] arguments) throws Exception {
        java.nio.file.Path trigger = java.nio.file.Path.of(arguments[0]);
        while (!java.nio.file.Files.exists(trigger)) {
            Thread.sleep(20);
        }
        throw new IllegalStateException("$CRASH_MESSAGE");
    }
}
"""

class NoAppDiagnosisTest {
    private val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
    private val agentJar = System.getProperty("cdb.agentJar")

    @Test
    fun `names a failed launch when no app is found`(
        @TempDir cdbHome: Path,
    ) {
        val source = Files.writeString(cdbHome.resolve("CrashAfterTrigger.java"), CRASH_AFTER_TRIGGER_SOURCE)
        val trigger = cdbHome.resolve("crash-now")

        withLaunchCleanup(cdbHome) {
            val launched = runCli(cdbHome, launchArguments(source, trigger))
            val appPid = liveApps(cdbHome).single().pid
            Files.createFile(trigger)
            val hasExited = awaitCondition(STARTUP_TIMEOUT_MS) { !isProcessAlive(appPid) }
            val devices = runCli(cdbHome, listOf("devices"))

            assertEquals(0, launched.statusCode, "Launch stderr: ${launched.stderr}")
            assertTrue(hasExited, "The launched app did not exit")
            assertEquals(NO_APP_EXIT_CODE, devices.statusCode, "Stderr: ${devices.stderr}")
            assertTrue(devices.stderr.contains("The last launch of Main"), "Stderr: ${devices.stderr}")
            assertTrue(devices.stderr.contains(FAILED_LAUNCH_LINE), "Stderr: ${devices.stderr}")
            assertTrue(devices.stderr.contains(CRASH_MESSAGE), "Stderr: ${devices.stderr}")
        }
    }

    private fun launchArguments(
        source: Path,
        trigger: Path,
    ): List<String> =
        listOf("launch", "--agent", agentJar, "--until", "agent", "--", java, source.toString(), trigger.toString())
}
