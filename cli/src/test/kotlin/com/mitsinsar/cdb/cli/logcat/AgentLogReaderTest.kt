package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunOutcome
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.LOGS_MAX_LIMIT
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.LogEntry
import com.mitsinsar.cdb.protocol.response.LogSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val FIRST_CAPTURE = "2026-12-01T09:00:00Z"
private const val SECOND_CAPTURE = "2026-12-01T09:10:00Z"

class AgentLogReaderTest {
    private val app = samplePortFile(pid = 4812L, name = "SampleAppKt")
    private val requests = mutableListOf<Command.Logs>()
    private val answers = ArrayDeque<RunOutcome>()
    private var isAppAlive = true
    private val exitWaits = mutableListOf<Pair<Long, Long>>()
    private val reader = AgentLogReader(app, ::answer, ::awaitExit)

    @Test
    fun `reads until the agent has no more`() {
        answers += succeeded(batch(listOf(1L, 2L), hasMore = true))
        answers += succeeded(batch(listOf(3L)))

        val read = reader.readNew() as LogRead.Lines

        assertEquals(listOf(1L, 2L, 3L), read.lines.map(LogLine::seq))
        assertEquals(listOf(Command.Logs(0L, LOGS_MAX_LIMIT), Command.Logs(2L, LOGS_MAX_LIMIT)), requests)
    }

    @Test
    fun `stops after a bounded number of requests when the agent always has more`() {
        val seqs = 1L..(AGENT_MAX_FETCHES_PER_READ + 1).toLong()
        seqs.forEach { seq -> answers += succeeded(batch(listOf(seq), hasMore = seq < seqs.last)) }

        val first = reader.readNew() as LogRead.Lines
        val next = reader.readNew() as LogRead.Lines

        assertEquals((1L..AGENT_MAX_FETCHES_PER_READ.toLong()).toList(), first.lines.map(LogLine::seq))
        assertEquals(listOf(seqs.last), next.lines.map(LogLine::seq))
    }

    @Test
    fun `notes a new capture`() {
        answers += succeeded(batch(emptyList()).copy(isNewCapture = true))

        val read = reader.readNew() as LogRead.Lines

        assertEquals(listOf(LogcatNoteText.captureStarted("SampleAppKt")), read.notes)
    }

    @Test
    fun `notes lines the agent did not keep`() {
        answers += succeeded(batch(listOf(1L, 2L)))
        answers += succeeded(batch(listOf(123L)))
        reader.readNew()

        val read = reader.readNew() as LogRead.Lines

        assertEquals(listOf(LogcatNoteText.linesNotKept(120L)), read.notes)
    }

    @Test
    fun `notes a restarted capture`() {
        answers += succeeded(batch(listOf(1L, 2L, 3L)))
        answers += succeeded(batch(emptyList()).copy(captureStartedAt = SECOND_CAPTURE))
        answers += succeeded(batch(listOf(1L, 2L)).copy(captureStartedAt = SECOND_CAPTURE))
        reader.readNew()

        val read = reader.readNew() as LogRead.Lines

        assertEquals(listOf(LogcatNoteText.CAPTURE_RESTARTED), read.notes)
        assertEquals(listOf(1L, 2L), read.lines.map(LogLine::seq))
        assertEquals(listOf(0L, 3L, 0L), requests.map(Command.Logs::after))
    }

    @Test
    fun `ends when the app has exited`() {
        answers += RunOutcome.Failed(CommandFailure(ExitCode.NO_APP, "Could not reach SampleAppKt"))
        isAppAlive = false

        val read = reader.readNew()

        assertEquals(LogRead.Ended(emptyList(), listOf(LogcatNoteText.exited("SampleAppKt (pid 4812)"))), read)
    }

    @Test
    fun `ends when the app exits shortly after its agent stops answering`() {
        val exitingReader = AgentLogReader(app, ::answer) { _, waitMs -> waitMs > 0 }
        answers += succeeded(batch(listOf(1L)))
        answers += RunOutcome.Failed(CommandFailure(ExitCode.NO_APP, "No running app is named \"4812\""))
        exitingReader.readNew()

        val read = exitingReader.readNew()

        assertEquals(LogRead.Ended(emptyList(), listOf(LogcatNoteText.exited("SampleAppKt (pid 4812)"))), read)
    }

    @Test
    fun `fails when the app keeps running after its agent stops answering`() {
        val lost = CommandFailure(ExitCode.NO_APP, "Could not reach SampleAppKt (pid 4812): read timed out.")
        answers += succeeded(batch(listOf(1L)))
        answers += RunOutcome.Failed(lost)
        reader.readNew()

        val read = reader.readNew()

        assertEquals(LogRead.Failed(lost), read)
        assertEquals(listOf(app.pid to AGENT_GONE_EXIT_WAIT_MS), exitWaits)
    }

    @Test
    fun `fails when the agent is too old`() {
        val tooOld = CommandFailure(ExitCode.NO_APP, "SampleAppKt (pid 4812) runs an agent too old for logs.")
        answers += RunOutcome.Failed(tooOld)

        assertEquals(LogRead.Failed(tooOld), reader.readNew())
    }

    private fun awaitExit(
        pid: Long,
        waitMs: Long,
    ): Boolean {
        exitWaits += pid to waitMs
        return !isAppAlive
    }

    private fun answer(logs: Command.Logs): RunOutcome {
        requests += logs
        return answers.removeFirst()
    }

    private fun batch(
        seqs: List<Long>,
        hasMore: Boolean = false,
    ): CommandResult.LogBatch = CommandResult.LogBatch(seqs.map(::entry), hasMore, FIRST_CAPTURE, isNewCapture = false)

    private fun succeeded(batch: CommandResult.LogBatch): RunOutcome = RunOutcome.Succeeded(app, batch)

    private fun entry(seq: Long): LogEntry =
        LogEntry(seq, FIRST_CAPTURE, LogSource.STDOUT, null, "main", null, "line $seq", null)
}
