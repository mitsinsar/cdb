package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val GRACE_MS = 5_000L

class KillPrinterTest {
    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val gracefulThenForced = StopPlan(StopMode.GRACEFUL_THEN_FORCED, GRACE_MS)

    @Test
    fun `prints one line per app`() {
        val stopped = listOf(StoppedApp(notes, StopResult.Graceful), StoppedApp(mail, StopResult.StillRunning))

        val text = KillPrinter.text(stopped, gracefulThenForced)

        assertEquals("Stopped Notes (pid 101)\nMail (pid 202) is still running", text)
    }

    @Test
    fun `says how long it waited before forcing`() {
        val text = KillPrinter.text(listOf(StoppedApp(notes, StopResult.Forced)), gracefulThenForced)

        assertEquals("Forced Notes (pid 101) to stop after 5s", text)
    }

    @Test
    fun `leaves out the wait when force skips the graceful step`() {
        val forcedOnly = StopPlan(StopMode.FORCED_ONLY, GRACE_MS)

        val text = KillPrinter.text(listOf(StoppedApp(notes, StopResult.Forced)), forcedOnly)

        assertEquals("Forced Notes (pid 101) to stop", text)
    }

    @Test
    fun `lists name pid and how as json`() {
        val stopped = listOf(StoppedApp(notes, StopResult.Forced), StoppedApp(mail, StopResult.StillRunning))

        val json = KillPrinter.json(stopped).toJsonText()

        assertEquals(
            """[{"name":"Notes","pid":101,"how":"forced"},{"name":"Mail","pid":202,"how":"still_running"}]""",
            json,
        )
    }
}
