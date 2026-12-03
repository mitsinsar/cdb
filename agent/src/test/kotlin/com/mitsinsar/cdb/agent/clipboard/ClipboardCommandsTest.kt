package com.mitsinsar.cdb.agent.clipboard

import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.util.concurrent.CountDownLatch

private const val TIMEOUT_MS = 50L
private const val CLIPBOARD_TEXT = "cdb-check"

class ClipboardCommandsTest {
    private class FakeClipboard(
        var held: Transferable? = null,
    ) : SystemClipboard {
        override fun contents(): Transferable? = held

        override fun replace(contents: Transferable) {
            held = contents
        }
    }

    private fun getOn(clipboard: SystemClipboard): Outcome =
        ClipboardGetCommand(ClipboardAccess(clipboard, TimedClipboardWait(TIMEOUT_MS)))
            .handle(Command.ClipboardGet) { false }

    private fun setOn(clipboard: SystemClipboard): Outcome =
        ClipboardSetCommand(ClipboardAccess(clipboard, TimedClipboardWait(TIMEOUT_MS)))
            .handle(Command.ClipboardSet(CLIPBOARD_TEXT)) { false }

    @Test
    fun `answers the text the clipboard holds`() {
        val outcome = getOn(FakeClipboard(StringSelection(CLIPBOARD_TEXT)))

        assertEquals(Outcome.Success(CommandResult.ClipboardText(CLIPBOARD_TEXT)), outcome)
    }

    @Test
    fun `answers no text when the clipboard is empty`() {
        val outcome = getOn(FakeClipboard())

        assertEquals(Outcome.Success(CommandResult.ClipboardText(null)), outcome)
    }

    @Test
    fun `answers no text when the clipboard holds no string`() {
        val imageOnly =
            object : Transferable {
                override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)

                override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.imageFlavor

                override fun getTransferData(flavor: DataFlavor): Any = error("not asked for")
            }

        val outcome = getOn(FakeClipboard(imageOnly))

        assertEquals(Outcome.Success(CommandResult.ClipboardText(null)), outcome)
    }

    @Test
    fun `puts the text on the clipboard`() {
        val clipboard = FakeClipboard()

        val outcome = setOn(clipboard)

        assertEquals(Outcome.Success(CommandResult.ClipboardWritten), outcome)
        assertEquals(CLIPBOARD_TEXT, clipboard.held?.getTransferData(DataFlavor.stringFlavor))
    }

    @Test
    fun `answers a timeout when the clipboard does not answer`() {
        val release = CountDownLatch(1)
        val blocking =
            object : SystemClipboard {
                override fun contents(): Transferable? = release.await().let { null }

                override fun replace(contents: Transferable) = Unit
            }

        val outcome = getOn(blocking)
        release.countDown()

        val error = (outcome as Outcome.Failure).error
        assertEquals("The clipboard did not answer within $TIMEOUT_MS ms", (error as AgentError.Timeout).message)
    }

    @Test
    fun `answers internal without the text when the clipboard fails`() {
        // Stands for a failure whose message echoes the text being set.
        val failing =
            object : SystemClipboard {
                override fun contents(): Transferable? = null

                override fun replace(contents: Transferable): Unit = error("Cannot hold $CLIPBOARD_TEXT")
            }

        val outcome = setOn(failing)

        val error = (outcome as Outcome.Failure).error
        val expected = "Putting the text on the clipboard failed: java.lang.IllegalStateException"
        assertEquals(AgentError.Internal(expected), error)
    }
}
