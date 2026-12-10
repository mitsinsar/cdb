package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.portFilePath
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import com.mitsinsar.cdb.protocol.discovery.appNameOf
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch

private const val TIMEOUT_MS = 1_000L
private const val BRIEF_TIMEOUT_MS = 50L
private const val NOTES_PID = 101L
private const val MAIL_PID = 20L
private const val OTHER_USER = "build"

internal class AttacherTest {
    @TempDir
    lateinit var home: Path

    private val clock = FakeClock()
    private val notes = samplePortFile(pid = NOTES_PID, name = "Notes")
    private val notesJvm = attachableJvmOf(NOTES_PID, "com.example.Notes")
    private val mailJvm = attachableJvmOf(MAIL_PID, "com.example.Mail")
    private val spec = AttachSpec("Notes", Path.of("/nonexistent/cdb-agent.jar"), "{}", TIMEOUT_MS)
    private val notesLabel = CliText.appLabel("Notes", NOTES_PID)

    @Test
    fun `reports an app whose agent answers as already attached`() {
        writePortFile(home, notes)
        val jvmAttach = FakeJvmAttach(listOf(notesJvm))

        val result = attacher(toolsOf(jvmAttach)).attach(spec)

        assertEquals(AttachResult.AlreadyAttached(notes), result)
        assertTrue(jvmAttach.loads.isEmpty())
    }

    @Test
    fun `finds an agent by its port file name`() {
        writePortFile(home, notes)

        val result = attacher(toolsOf(FakeJvmAttach())).attach(spec)

        assertEquals(AttachResult.AlreadyAttached(notes), result)
    }

    @Test
    fun `removes a stale port file and attaches`() {
        val stale = notes.copy(token = "stale")
        val fresh = notes.copy(token = "fresh")
        writePortFile(home, stale)
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { writeAndLoaded(fresh) }
        val askInfo = { portFile: PortFile, _: Long -> if (portFile.token == "stale") refused else infoAnswer }

        val result = attacher(toolsOf(jvmAttach).copy(askInfo = askInfo)).attach(spec)

        assertEquals(AttachResult.Attached(fresh), result)
        assertEquals(1, jvmAttach.loads.size)
    }

    @Test
    fun `refuses a stale port file's pid that is no longer a listed JVM`() {
        writePortFile(home, notes)
        val jvmAttach = FakeJvmAttach(listOf(mailJvm))

        val result = attacher(toolsOf(jvmAttach).copy(askInfo = { _, _ -> refused })).attach(spec)

        val labels = listOf(CliText.appLabel("Mail", MAIL_PID))
        assertEquals(failed(ExitCode.NO_APP, AttachTargetText.notJvm(NOTES_PID, labels)), result)
        assertTrue(jvmAttach.loads.isEmpty())
    }

    @Test
    fun `refuses to load next to an agent that does not answer`() {
        writePortFile(home, notes)
        val jvmAttach = FakeJvmAttach(listOf(notesJvm))
        val silent = { _: PortFile, _: Long -> ClientResult.Unreachable("timed out") }

        val result = attacher(toolsOf(jvmAttach).copy(askInfo = silent)).attach(spec)

        assertEquals(failed(ExitCode.NO_APP, AttachOutcomeText.existingAgentSilent(notesLabel, "timed out")), result)
        assertTrue(jvmAttach.loads.isEmpty())
    }

    @Test
    fun `reports a pid with no process`() {
        val result =
            attacher(
                toolsOf(FakeJvmAttach()).copy(lookUpProcess = {
                    ProcessLookup.NotRunning
                }),
            ).attach(spec.copy(query = "999"))

        assertEquals(failed(ExitCode.NO_APP, AttachTargetText.noSuchPid(999)), result)
    }

    @Test
    fun `refuses a pid that is not a JVM without attaching to it`() {
        val jvmAttach = FakeJvmAttach(listOf(notesJvm))

        val result = attacher(toolsOf(jvmAttach)).attach(spec.copy(query = "999"))

        assertEquals(failed(ExitCode.NO_APP, AttachTargetText.notJvm(999, listOf(notesLabel))), result)
        assertTrue(jvmAttach.loads.isEmpty())
    }

    @Test
    fun `reports an unlisted pid of another user as theirs`() {
        val tools = toolsOf(FakeJvmAttach()).copy(lookUpProcess = { ProcessLookup.Running(OTHER_USER) })

        val result = attacher(tools).attach(spec.copy(query = "999"))

        val label = CliText.appLabel(appNameOf(null), 999)
        assertEquals(failed(ExitCode.NO_APP, AttachTargetText.anotherUser(label, OTHER_USER, FAKE_USER)), result)
    }

    @Test
    fun `attaches to a JVM whose user carries the computer or domain`() {
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { writeAndLoaded(notes) }
        val tools = toolsOf(jvmAttach).copy(lookUpProcess = { ProcessLookup.Running("WORKSTATION\\$FAKE_USER") })

        val result = attacher(tools).attach(spec)

        assertEquals(AttachResult.Attached(notes), result)
    }

    @Test
    fun `reports a JVM of another user`() {
        val tools = toolsOf(FakeJvmAttach(listOf(notesJvm))).copy(lookUpProcess = { ProcessLookup.Running(OTHER_USER) })

        val result = attacher(tools).attach(spec)

        assertEquals(failed(ExitCode.NO_APP, AttachTargetText.anotherUser(notesLabel, OTHER_USER, FAKE_USER)), result)
    }

    @Test
    fun `lists the attachable JVMs when no name matches`() {
        val labels = listOf(CliText.appLabel("Mail", MAIL_PID), notesLabel)

        val result = attacher(toolsOf(FakeJvmAttach(listOf(notesJvm, mailJvm)))).attach(spec.copy(query = "Setings"))

        assertEquals(failed(ExitCode.NO_APP, AttachTargetText.noMatch("Setings", labels)), result)
    }

    @ParameterizedTest
    @MethodSource("refusalsWithNextStep")
    fun `reports each refusal with its next step`(
        refusal: AttachRefusal,
        nextStep: String,
    ) {
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { LoadOutcome.Refused(refusal) }

        val result = attacher(toolsOf(jvmAttach)).attach(spec) as AttachResult.Failed

        assertEquals(CommandFailure(ExitCode.NO_APP, AttachRefusalText.refusal(notesLabel, refusal)), result.failure)
        assertTrue(result.failure.message.contains(nextStep), "Message: ${result.failure.message}")
    }

    @Test
    fun `reports a target older than the agent`() {
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { LoadOutcome.TargetTooOld(8, 11) }

        val result = attacher(toolsOf(jvmAttach)).attach(spec)

        assertEquals(failed(ExitCode.NO_APP, AttachOutcomeText.targetTooOld(notesLabel, 8, 11)), result)
    }

    @Test
    fun `reports a runtime without jdk attach`() {
        val result = attacher(toolsOf(FakeJvmAttach(listOf(notesJvm)) { LoadOutcome.AttachUnavailable })).attach(spec)

        val message = (result as AttachResult.Failed).failure.message
        assertEquals(ExitCode.NO_APP, result.failure.exitCode)
        assertTrue(message.contains("jdk.attach"), "Message: $message")
    }

    @Test
    fun `says jdk attach is missing when attaching to a pid without it`() {
        val result = attacher(toolsOf(MissingJdkAttach)).attach(spec.copy(query = "999"))

        val message = (result as AttachResult.Failed).failure.message
        assertEquals(ExitCode.NO_APP, result.failure.exitCode)
        assertTrue(message.contains("jdk.attach"), "Message: $message")
    }

    @Test
    fun `fails at once when the agent wrote no port file`() {
        val result = attacher(toolsOf(FakeJvmAttach(listOf(notesJvm)))).attach(spec)

        val appsFolder = PortFileLocation.appsDirectory(home)
        assertEquals(failed(ExitCode.NO_APP, AttachOutcomeText.noPortFile(notesLabel, appsFolder)), result)
        assertEquals(0, clock.pauseCount)
        assertEquals(0L, clock.nowMs)
    }

    @Test
    fun `reports an attach that does not finish in time`() {
        val release = CountDownLatch(1)
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { release.await().let { LoadOutcome.Loaded } }

        val result = attacher(toolsOf(jvmAttach)).attach(spec.copy(timeoutMs = BRIEF_TIMEOUT_MS))
        release.countDown()

        val message = AttachOutcomeText.attachNotFinished(notesLabel, "50ms")
        assertEquals(failed(ExitCode.CHECK_FAILED, message), result)
    }

    @Test
    fun `starts the timeout once the target is found`() {
        val slowListing =
            object : JvmAttach by FakeJvmAttach(onLoad = { writeAndLoaded(notes) }) {
                override fun listJvms(): JvmListing {
                    clock.pause(TIMEOUT_MS)
                    return JvmListing.Listed(listOf(notesJvm))
                }
            }

        val result = attacher(toolsOf(slowListing)).attach(spec)

        assertEquals(AttachResult.Attached(notes), result)
    }

    @Test
    fun `times out when the agent never answers`() {
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { writeAndLoaded(notes) }
        val silent = { _: PortFile, _: Long -> ClientResult.Unreachable("no answer") }

        val result = attacher(toolsOf(jvmAttach).copy(askInfo = silent)).attach(spec)

        assertEquals(failed(ExitCode.CHECK_FAILED, AttachOutcomeText.agentSilentInTime(notesLabel, "1s")), result)
        assertTrue(clock.nowMs >= TIMEOUT_MS)
    }

    @Test
    fun `reports an agent that answers with an internal error`() {
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { writeAndLoaded(notes) }
        val broken = { _: PortFile, _: Long ->
            ClientResult.Answered(Response.Outcome.Failure(AgentError.Internal("boom")))
        }

        val result = attacher(toolsOf(jvmAttach).copy(askInfo = broken)).attach(spec) as AttachResult.Failed

        assertEquals(ExitCode.AGENT_ERROR, result.failure.exitCode)
        assertTrue(result.failure.message.contains("boom"))
    }

    @Test
    fun `attaches and returns the agent's port file`() {
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { writeAndLoaded(notes) }
        val reported = mutableListOf<String>()

        val result = attacher(toolsOf(jvmAttach), reported::add).attach(spec)

        assertEquals(AttachResult.Attached(notes), result)
        assertEquals(listOf(notesLabel), reported)
        assertTrue(Files.exists(portFilePath(home, notes)))
        assertFalse(jvmAttach.loads.isEmpty())
    }

    private fun toolsOf(jvmAttach: JvmAttach): AttachTools = attachToolsOf(jvmAttach, clock)

    private fun attacher(
        tools: AttachTools,
        reportTarget: (String) -> Unit = {},
    ): Attacher = Attacher(allAliveAppDirectory(home), tools, reportTarget)

    private fun writeAndLoaded(portFile: PortFile): LoadOutcome {
        writePortFile(home, portFile)
        return LoadOutcome.Loaded
    }

    companion object {
        private val refused = ClientResult.Refused("token refused")

        @JvmStatic
        fun refusalsWithNextStep(): List<Array<Any>> =
            listOf(
                arrayOf(AttachRefusal.AttachDisabled, "-XX:+DisableAttachMechanism"),
                arrayOf(AttachRefusal.DynamicLoadingDisabled, "-XX:+EnableDynamicAgentLoading"),
                arrayOf(AttachRefusal.NoInstrument, "cdb launch --jar"),
                arrayOf(AttachRefusal.AgentFailedToInitialize, "failed to initialize"),
                arrayOf(AttachRefusal.Other("Premature EOF"), "Premature EOF"),
            )
    }
}

private fun failed(
    code: ExitCode,
    message: String,
): AttachResult = AttachResult.Failed(CommandFailure(code, message))
