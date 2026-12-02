package dev.cdb.cli.mcp

import dev.cdb.cli.KillText
import dev.cdb.cli.kill.CheckedApp
import dev.cdb.cli.kill.KillReport
import dev.cdb.cli.stop.StopMode
import dev.cdb.cli.stop.StopPlan
import dev.cdb.cli.stop.StopResult
import dev.cdb.cli.stop.StoppedApp
import dev.cdb.cli.stop.VerifiedApp
import dev.cdb.client.samplePortFile
import dev.cdb.mcp.tools.cdb.ToolAnswer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val GRACE_MS = 5_000L

class KillCallTest {
    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")

    @Test
    fun `names the stopped apps beside the problems when a kill partly fails`() {
        val verifiedNotes = CheckedApp.Verified(VerifiedApp(notes, ProcessHandle.current()))
        val report =
            KillReport(
                checked = listOf(verifiedNotes, CheckedApp.Gone(mail)),
                stopped = listOf(StoppedApp(notes, StopResult.Graceful)),
                plan = StopPlan(StopMode.GRACEFUL_THEN_FORCED, GRACE_MS),
            )

        val answer = killAnswerOf(report)

        val expected = "Stopped Notes (pid 101)\n" + KillText.noProcess("Mail (pid 202)", mail.pid)
        assertEquals(ToolAnswer.Failed(expected), answer)
    }
}
