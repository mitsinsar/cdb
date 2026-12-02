package dev.cdb.cli.mcp

import dev.cdb.cli.attach.AttachPrinter
import dev.cdb.cli.attach.AttachRefusal
import dev.cdb.cli.attach.AttachRefusalText
import dev.cdb.cli.attach.AttachableJvm
import dev.cdb.cli.attach.Attacher
import dev.cdb.cli.attach.FakeClock
import dev.cdb.cli.attach.FakeJvmAttach
import dev.cdb.cli.attach.LoadOutcome
import dev.cdb.cli.attach.attachToolsOf
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.mcp.tools.cdb.AttachRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val NOTES_PID = 101L
private const val NOTES_LABEL = "Notes (pid 101)"

class AttachCallTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = NOTES_PID, name = "Notes")
    private val notesJvm = AttachableJvm(NOTES_PID, "Notes")

    @Test
    fun `answers the attached app as text and json`() {
        val jvmAttach =
            FakeJvmAttach(listOf(notesJvm)) {
                writePortFile(home, notes)
                LoadOutcome.Loaded
            }

        val answer = callOf(jvmAttach).attach(AttachRequest(app = "Notes"))

        val json = AttachPrinter.json(notes, isAlreadyAttached = false)
        assertEquals(ToolAnswer.Succeeded("Attached to $NOTES_LABEL.", json), answer)
    }

    @Test
    fun `answers a refusal as a failure`() {
        val refusal = AttachRefusal.DynamicLoadingDisabled
        val jvmAttach = FakeJvmAttach(listOf(notesJvm)) { LoadOutcome.Refused(refusal) }

        val answer = callOf(jvmAttach).attach(AttachRequest(app = "Notes"))

        assertEquals(ToolAnswer.Failed(AttachRefusalText.refusal(NOTES_LABEL, refusal)), answer)
    }

    private fun callOf(jvmAttach: FakeJvmAttach): AttachCall {
        val tools = attachToolsOf(jvmAttach, FakeClock())
        return AttachCall(Attacher(allAliveAppDirectory(home), tools) {}, home.resolve("cdb-agent.jar"), home)
    }
}
