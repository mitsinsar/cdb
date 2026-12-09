package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_QUIET_FOR_MS
import com.mitsinsar.cdb.client.wait.DEFAULT_WAIT_TIMEOUT_MS
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.DEFAULT_WAIT_POLL_MS
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.nio.file.Path
import java.time.Duration
import java.util.Base64

class CdbAppCommandsTest {
    private val sent = mutableListOf<Command>()
    private val save = Select.text("Save")
    private val firstWindow = WindowSelector.ByIndex(0)
    private val node =
        UiNode("Button", "Save", null, emptySet(), null, Bounds(0.0, 0.0, 10.0, 10.0), null, 0, emptyList())
    private val window =
        WindowInfo(0, "Notes", WindowKind.FRAME, Bounds(0.0, 0.0, 100.0, 100.0), 1.0, emptyList(), null)

    @Test
    fun `dumps the windows of the app`() {
        val tree = WindowTree(index = 0, title = "Notes", root = node)

        val windows = appAnswering(CommandResult.TreeResult(listOf(tree), hasTestTags = true)).dump(firstWindow)

        assertSent(Command.Dump(firstWindow), listOf(tree), windows)
    }

    @Test
    fun `finds the elements matching a target`() {
        val nodes = appAnswering(CommandResult.Matches(listOf(node))).find(save)

        assertSent(Command.Find(save, window = null), listOf(node), nodes)
    }

    @Test
    fun `returns no elements when none matches the target`() {
        val missing = AgentError.NotFound(listOf("Save as"), MissingSubject.ELEMENT)

        val nodes = appFailing(missing).find(save)

        assertEquals(emptyList<UiNode>(), nodes)
    }

    @Test
    fun `refuses a find when no window matches`() {
        val missing = AgentError.NotFound(listOf("Notes"), MissingSubject.WINDOW)

        val refusal = assertThrows<CdbException.Refused> { appFailing(missing).find(save, firstWindow) }

        assertEquals(missing, refusal.error)
    }

    @Test
    fun `taps an element by text`() {
        val tapped = appAnswering(CommandResult.Tapped(node)).tap("Save")

        assertSent(Command.Tap(save, window = null, DEFAULT_TARGET_WAIT_MS), node, tapped)
    }

    @Test
    fun `sends the default target wait with a tap`() {
        appAnswering(CommandResult.Tapped(node)).tap(save)

        assertEquals(listOf<Command>(Command.Tap(save, window = null, targetWaitMs = 2_000L)), sent)
    }

    @Test
    fun `sends no wait when asked for zero`() {
        appAnswering(CommandResult.Tapped(node)).tap(save, targetWaitMs = 0L)

        assertEquals(listOf<Command>(Command.Tap(save, window = null, targetWaitMs = 0L)), sent)
    }

    @Test
    fun `sends the asked wait with a clear`() {
        appAnswering(CommandResult.Typed(node, characterCount = 0)).clear(save, targetWaitMs = 700L)

        assertEquals(700L, (sent.single() as Command.Type).targetWaitMs)
    }

    @Test
    fun `waits the default time for type's target`() {
        appAnswering(CommandResult.Typed(node, characterCount = 2)).type("hi", save)

        assertEquals(DEFAULT_TARGET_WAIT_MS, (sent.single() as Command.Type).targetWaitMs)
    }

    @Test
    fun `taps an element by target in a window`() {
        val tapped = appAnswering(CommandResult.Tapped(node)).tap(save, firstWindow)

        assertSent(Command.Tap(save, firstWindow, DEFAULT_TARGET_WAIT_MS), node, tapped)
    }

    @Test
    fun `sends scroll to`() {
        val answer = CommandResult.ScrolledTo(node, steps = 6)

        val scrolled = appAnswering(answer).scrollTo(save)

        assertSent(Command.ScrollTo(save, window = null), answer, scrolled)
    }

    @Test
    fun `sends the window with scroll to`() {
        appAnswering(CommandResult.ScrolledTo(node, steps = 0)).scrollTo(save, firstWindow)

        assertEquals(listOf<Command>(Command.ScrollTo(save, firstWindow)), sent)
    }

    @Test
    fun `waits the default time for the element of scroll to`() {
        appAnswering(CommandResult.ScrolledTo(node, steps = 1)).scrollTo(save)

        assertEquals(DEFAULT_TARGET_WAIT_MS, (sent.single() as Command.ScrollTo).targetWaitMs)
    }

    @Test
    fun `throws refused when the element stays scrolled out`() {
        val stuck = AgentError.NotFound(emptyList(), MissingSubject.ELEMENT, NotFoundReason.STILL_SCROLLED_OUT, 50)

        val refusal = assertThrows<CdbException.Refused> { appFailing(stuck).scrollTo(save) }

        assertEquals(stuck, refusal.error)
    }

    @Test
    fun `types into a field and returns the character count`() {
        val count = appAnswering(CommandResult.Typed(node, characterCount = 5)).type("hello", save)

        assertSent(Command.Type("hello", save, window = null, targetWaitMs = DEFAULT_TARGET_WAIT_MS), 5, count)
    }

    @Test
    fun `clears a field without typing`() {
        appAnswering(CommandResult.Typed(node, characterCount = 0)).clear(save)

        assertEquals(
            listOf(Command.Type("", save, window = null, clear = true, targetWaitMs = DEFAULT_TARGET_WAIT_MS)),
            sent,
        )
    }

    @Test
    fun `presses keys in order`() {
        val keys = arrayOf(KeyPress(KeyName.S, setOf(KeyModifier.META)), KeyPress(KeyName.ENTER))

        appAnswering(CommandResult.Pressed(node = null)).key(*keys)

        assertEquals(listOf(Command.Key(keys.toList(), target = null, window = null)), sent)
    }

    @Test
    fun `waits until an element appears and returns it`() {
        val found = appAnswering(CommandResult.Waited(WaitOutcome.Found(node))).waitFor(save, Duration.ofSeconds(3))

        assertSent(waitCommand(WaitCondition.Appears(save), timeoutMs = 3_000L), node, found)
    }

    @Test
    fun `waits until an element is gone`() {
        appAnswering(CommandResult.Waited(WaitOutcome.Gone)).waitUntilGone(save, window = firstWindow)

        assertEquals(listOf(waitCommand(WaitCondition.Gone(save), DEFAULT_WAIT_TIMEOUT_MS, firstWindow)), sent)
    }

    @Test
    fun `waits until the app is idle`() {
        appAnswering(CommandResult.Waited(WaitOutcome.Idle)).waitUntilIdle()

        assertEquals(listOf(waitCommand(WaitCondition.Idle, DEFAULT_WAIT_TIMEOUT_MS)), sent)
    }

    @Test
    fun `asserts an element and returns it`() {
        val asserted = appAnswering(CommandResult.Asserted(node)).assertElement(save, ElementCheck.Gone)

        assertSent(Command.Assert(save, ElementCheck.Gone, window = null), node, asserted)
    }

    @Test
    fun `returns the screenshot as png bytes`() {
        val png = byteArrayOf(PNG_FIRST_BYTE, 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())
        val answer =
            CommandResult.ScreenshotResult(
                Base64.getEncoder().encodeToString(png),
                1,
                1,
                1.0,
                CaptureMethod.PAINT,
            )

        val bytes = appAnswering(answer).screenshot()

        assertEquals(listOf(Command.Screenshot(window = null)), sent)
        assertArrayEquals(png, bytes)
    }

    @Test
    fun `lists the windows of the app`() {
        val windows = appAnswering(CommandResult.WindowList(listOf(window))).windows()

        assertSent(Command.ListWindows, listOf(window), windows)
    }

    @Test
    fun `asks the app to quit and returns the windows asked to close`() {
        val closed = appAnswering(CommandResult.QuitRequested(closedWindows = 2)).quit()

        assertSent(Command.Quit, 2, closed)
    }

    @Test
    fun `sends absolute paths when choosing a file`() {
        val relative = Path.of("exports", "..", "notes.txt")
        val answer = CommandResult.FileDialogChosen(window, listOf("ignored"), areFilesSet = true)

        appAnswering(answer).chooseFile(relative)

        val expected = relative.toAbsolutePath().normalize().toString()
        assertEquals(listOf(Command.DialogChoose(window = null, paths = listOf(expected))), sent)
    }

    @Test
    fun `returns the chosen result`() {
        val answer = CommandResult.FileDialogChosen(window, listOf("/tmp/notes.txt"), areFilesSet = true)

        val path = Path.of("/tmp/notes.txt")

        val chosen = appAnswering(answer).chooseFile(listOf(path), firstWindow)

        val expected = path.toAbsolutePath().normalize().toString()
        assertEquals(answer, chosen)
        assertEquals(listOf(Command.DialogChoose(firstWindow, listOf(expected))), sent)
    }

    @Test
    fun `throws refused when no file dialog is open`() {
        val missing = AgentError.NotFound(emptyList(), MissingSubject.FILE_DIALOG)

        val refusal = assertThrows<CdbException.Refused> { appFailing(missing).chooseFile(Path.of("/tmp/a.txt")) }

        assertEquals(missing, refusal.error)
    }

    @Test
    fun `cancels the file dialog`() {
        val answer = CommandResult.FileDialogCancelled(window)

        val cancelled = appAnswering(answer).cancelFileDialog(firstWindow)

        assertSent(Command.DialogCancel(firstWindow), answer, cancelled)
    }

    @Test
    fun `throws unexpected result when the agent answers another kind`() {
        val other = CommandResult.Matches(emptyList())

        val error = assertThrows<CdbException.UnexpectedResult> { appAnswering(other).tap("Save") }

        val expected = "Notes (pid 101) answered tap with an unexpected result: Matches"
        assertEquals(listOf<Any>(other, expected), listOf<Any?>(error.result, error.message))
    }

    private fun assertSent(
        command: Command,
        expected: Any?,
        actual: Any?,
    ) {
        assertEquals(listOf<Any?>(listOf(command), expected), listOf(sent, actual))
    }

    private fun waitCommand(
        condition: WaitCondition,
        timeoutMs: Long,
        window: WindowSelector? = null,
    ): Command.Wait = Command.Wait(condition, window, timeoutMs, DEFAULT_WAIT_POLL_MS, DEFAULT_WAIT_QUIET_FOR_MS)

    private fun appAnswering(result: CommandResult): CdbApp =
        CdbApp(samplePortFile(pid = 101, name = "Notes"), "0.2.0") { _, command, _ ->
            sent += command
            ClientResult.Answered(Response.Outcome.Success(result))
        }

    private fun appFailing(error: AgentError): CdbApp =
        CdbApp(samplePortFile(pid = 101, name = "Notes"), "0.2.0") { _, command, _ ->
            sent += command
            ClientResult.Answered(Response.Outcome.Failure(error))
        }

    private companion object {
        const val PNG_FIRST_BYTE: Byte = -119
    }
}
