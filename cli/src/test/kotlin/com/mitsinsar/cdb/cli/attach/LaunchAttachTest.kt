package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.launch.bundle.AgentLoadAttempt
import com.mitsinsar.cdb.cli.launch.bundle.AgentRequest
import com.mitsinsar.cdb.cli.launch.bundle.JvmPids
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

private const val APP_PID = 4812L
private const val LOAD_TIMEOUT_MS = 1_000L

class LaunchAttachTest {
    private val request = AgentRequest(Path.of("/opt/cdb/cdb-agent.jar"), "{}", "My App")
    private val appLabel = CliText.appLabel("My App", APP_PID)

    @Test
    fun `lists the pids of the attachable jvms`() {
        val jvmAttach =
            FakeJvmAttach(
                listOf(attachableJvmOf(APP_PID, "com.example.MainKt"), attachableJvmOf(7L, "com.example.Other")),
            )

        assertEquals(JvmPids.Listed(setOf(APP_PID, 7L)), LaunchAttach(jvmAttach).listJvmPids())
    }

    @Test
    fun `says jdk attach is missing when cdb runs without it`() {
        val listing = LaunchAttach(MissingJdkAttach).listJvmPids() as JvmPids.Unavailable

        assertTrue(listing.failure.message.contains("jdk.attach"), listing.failure.message)
    }

    @Test
    fun `loads the agent with the launch's options`() {
        val jvmAttach = FakeJvmAttach()

        val attempt = LaunchAttach(jvmAttach).loadAgent(APP_PID, request, LOAD_TIMEOUT_MS)

        assertEquals(AgentLoadAttempt.Loaded, attempt)
        assertEquals(listOf(APP_PID to "{}"), jvmAttach.loads.map { load -> load.pid to load.options })
    }

    @Test
    fun `reports a jvm that is not ready yet as not ready`() {
        val refusal = AttachRefusal.NotReady("not ready")
        val jvmAttach = FakeJvmAttach { LoadOutcome.Refused(refusal) }

        val attempt = LaunchAttach(jvmAttach).loadAgent(APP_PID, request, LOAD_TIMEOUT_MS)

        val failure = CommandFailure(ExitCode.NO_APP, AttachRefusalText.refusal(appLabel, refusal))
        assertEquals(AgentLoadAttempt.NotReady(failure), attempt)
    }

    @Test
    fun `reports a runtime without java instrument`() {
        val jvmAttach = FakeJvmAttach { LoadOutcome.Refused(AttachRefusal.NoInstrument) }

        val attempt = LaunchAttach(jvmAttach).loadAgent(APP_PID, request, LOAD_TIMEOUT_MS)

        assertEquals(AgentLoadAttempt.NoInstrument, attempt)
    }

    @Test
    fun `reports any other refusal as attach does`() {
        val refusal = AttachRefusal.DynamicLoadingDisabled
        val jvmAttach = FakeJvmAttach { LoadOutcome.Refused(refusal) }

        val attempt = LaunchAttach(jvmAttach).loadAgent(APP_PID, request, LOAD_TIMEOUT_MS)

        val failure = CommandFailure(ExitCode.NO_APP, AttachRefusalText.refusal(appLabel, refusal))
        assertEquals(AgentLoadAttempt.Failed(failure), attempt)
    }

    @Test
    fun `refuses an agent path with an equals sign without attaching`() {
        val jvmAttach = FakeJvmAttach()
        val agentJar = Path.of("/opt/a=b/cdb-agent.jar")

        val attempt = LaunchAttach(jvmAttach).loadAgent(APP_PID, request.copy(agentJar = agentJar), LOAD_TIMEOUT_MS)

        val failure = CommandFailure(ExitCode.BAD_USAGE, AttachText.agentPathHasEquals(agentJar.toString()))
        assertEquals(AgentLoadAttempt.Failed(failure), attempt)
        assertEquals(emptyList<AgentLoad>(), jvmAttach.loads)
    }
}
