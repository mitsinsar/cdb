package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.noDiagnosis
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.discovery.SweptApps
import com.mitsinsar.cdb.client.portFilePath
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64

class ScreenshotFrameSourceTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")

    private val png = byteArrayOf(1, 2, 3)
    private val screenshot =
        CommandResult.ScreenshotResult(
            Base64.getEncoder().encodeToString(png),
            200,
            100,
            2.0,
            CaptureMethod.SKIKO_SNAPSHOT,
        )

    @Test
    fun `reads a frame`() {
        writePortFile(home, notes)

        val read = sourceAnswering { ClientResult.Answered(Response.Outcome.Success(screenshot)) }.next()

        val frame = read as FrameRead.Frame
        assertArrayEquals(png, frame.png)
        assertEquals(2.0, frame.scale)
    }

    @Test
    fun `keeps asking the app of the first frame`() {
        writePortFile(home, notes)
        val source = sourceAnswering { ClientResult.Answered(Response.Outcome.Success(screenshot)) }
        source.next()
        writePortFile(home, samplePortFile(pid = 202, name = "Mail"))

        val read = source.next()

        assertTrue(read is FrameRead.Frame, "Read: $read")
    }

    @Test
    fun `reads a window miss as window gone`() {
        writePortFile(home, notes)
        val miss = AgentError.NotFound(emptyList(), subject = MissingSubject.WINDOW)

        val read = sourceAnswering { ClientResult.Answered(Response.Outcome.Failure(miss)) }.next()

        assertEquals(ExitCode.CHECK_FAILED, (read as FrameRead.WindowGone).failure.exitCode)
    }

    @Test
    fun `reads an unreachable app as app gone`() {
        writePortFile(home, notes)

        val read = sourceAnswering { ClientResult.Refused("Connection refused") }.next()

        assertEquals(ExitCode.NO_APP, (read as FrameRead.AppGone).failure.exitCode)
    }

    @Test
    fun `does not diagnose when the app quits during the recording`() {
        writePortFile(home, notes)
        val diagnosed = mutableListOf<SweptApps>()
        val recordSweep: DiagnoseNoApp = { swept ->
            diagnosed.add(swept)
            emptyList()
        }
        val source = sourceAnswering(recordSweep) { ClientResult.Answered(Response.Outcome.Success(screenshot)) }
        source.next()
        Files.delete(portFilePath(home, notes))

        val read = source.next()

        assertTrue(read is FrameRead.AppGone, "Read: $read")
        assertEquals(emptyList<SweptApps>(), diagnosed)
    }

    private fun sourceAnswering(
        diagnoseNoApp: DiagnoseNoApp = noDiagnosis,
        send: (Command) -> ClientResult,
    ): ScreenshotFrameSource {
        val runner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore(), diagnoseNoApp),
            ) { _, command, _ -> send(command) }
        return ScreenshotFrameSource(runner, app = null, window = null)
    }
}
