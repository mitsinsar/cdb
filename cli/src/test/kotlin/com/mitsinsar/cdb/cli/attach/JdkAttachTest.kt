package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.protocol.discovery.AgentArguments
import com.mitsinsar.cdb.protocol.discovery.AgentArgumentsCodec
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val PORT_FILE_WAIT_MS = 10_000L
private const val PORT_FILE_POLL_MS = 20L
private const val NEWER_THAN_ANY_JAVA = 99
private const val DYNAMIC_LOADING_MINIMUM_JAVA = 21
private const val NO_PORT_FILE_WAIT_MS = 500L

class JdkAttachTest {
    private val attach = JdkAttach()

    @Test
    fun `lists a running JVM under its app name`() {
        SleepingJvmProcess.start().use { jvm ->
            val listed = jvmsOrEmpty(attach.listJvms())

            assertTrue(
                listed.any { listedJvm -> listedJvm.pid == jvm.pid && listedJvm.name == "SleepingJvmKt" },
                "Listed: $listed",
            )
        }
    }

    @Test
    fun `loads the agent into a running JVM`(
        @TempDir home: Path,
    ) {
        SleepingJvmProcess.start().use { jvm ->
            val outcome = attach.loadAgent(loadOf(jvm.pid, home))

            assertEquals(LoadOutcome.Loaded, outcome)
            assertTrue(awaitPortFile(home, jvm.pid))
        }
    }

    @Test
    fun `reports dynamic loading turned off`(
        @TempDir home: Path,
    ) {
        assumeTrue(Runtime.version().feature() >= DYNAMIC_LOADING_MINIMUM_JAVA)
        SleepingJvmProcess.start(listOf("-XX:-EnableDynamicAgentLoading")).use { jvm ->
            val outcome = attach.loadAgent(loadOf(jvm.pid, home))

            assertEquals(LoadOutcome.Refused(AttachRefusal.DynamicLoadingDisabled), outcome)
        }
    }

    @Test
    fun `fails with the attach-disabled message and exit 3 when the JVM turns attach off`(
        @TempDir home: Path,
    ) {
        SleepingJvmProcess.start(listOf("-XX:+DisableAttachMechanism")).use { jvm ->
            val outcome = attach.loadAgent(loadOf(jvm.pid, home))
            val failure = loadFailureOf(outcome, "SleepingJvmKt (pid ${jvm.pid})")

            assertEquals(LoadOutcome.Refused(AttachRefusal.AttachDisabled), outcome)
            assertEquals(ExitCode.NO_APP, failure?.exitCode)
            assertTrue(failure?.message?.contains("-XX:+DisableAttachMechanism") == true, "Failure: $failure")
        }
    }

    @Test
    fun `reports a target older than the agent`(
        @TempDir home: Path,
    ) {
        SleepingJvmProcess.start().use { jvm ->
            val outcome = attach.loadAgent(loadOf(jvm.pid, home, agentJavaRelease = NEWER_THAN_ANY_JAVA))

            assertTrue(outcome is LoadOutcome.TargetTooOld, "Outcome: $outcome")
            assertFalse(awaitPortFile(home, jvm.pid, NO_PORT_FILE_WAIT_MS))
        }
    }
}

private fun loadOf(
    pid: Long,
    home: Path,
    agentJavaRelease: Int? = null,
): AgentLoad {
    val options = AgentArgumentsCodec.encode(AgentArguments(cdbHome = home.toString()))
    return AgentLoad(pid, bundledAgentJar, options, agentJavaRelease)
}

private fun awaitPortFile(
    home: Path,
    pid: Long,
    timeoutMs: Long = PORT_FILE_WAIT_MS,
): Boolean {
    val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
    while (System.nanoTime() < deadline) {
        if (Files.exists(PortFileLocation.pathFor(home, pid))) return true
        Thread.sleep(PORT_FILE_POLL_MS)
    }
    return false
}
