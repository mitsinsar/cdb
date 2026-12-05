package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.attach.AttachPrinter
import com.mitsinsar.cdb.cli.attach.AttachRefusal
import com.mitsinsar.cdb.cli.attach.AttachRefusalText
import com.mitsinsar.cdb.cli.attach.Attacher
import com.mitsinsar.cdb.cli.attach.FakeClock
import com.mitsinsar.cdb.cli.attach.FakeJvmAttach
import com.mitsinsar.cdb.cli.attach.LoadOutcome
import com.mitsinsar.cdb.cli.attach.attachToolsOf
import com.mitsinsar.cdb.cli.attach.attachableJvmOf
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.AttachRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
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
    private val notesJvm = attachableJvmOf(NOTES_PID, "com.example.Notes")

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
