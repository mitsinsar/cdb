package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.KillText
import com.mitsinsar.cdb.cli.kill.CheckedApp
import com.mitsinsar.cdb.cli.kill.KillReport
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.cli.stop.VerifiedApp
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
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
