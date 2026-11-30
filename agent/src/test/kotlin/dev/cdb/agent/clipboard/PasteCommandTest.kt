package dev.cdb.agent.clipboard

import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.input.FocusFinder
import dev.cdb.agent.input.FocusLookup
import dev.cdb.agent.input.KeySender
import dev.cdb.agent.input.KeySteps
import dev.cdb.agent.input.MAX_TYPE_UNITS
import dev.cdb.agent.input.RecompositionWait
import dev.cdb.agent.input.pasteChord
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.wait.RecomposerRead
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyModifier
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Component
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.event.KeyEvent
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val PASTED_TEXT = "hunter2"
private const val USER_TEXT = "the user's own text"
private const val TIMEOUT_MS = 2_000L
private const val SHORT_TIMEOUT_MS = 200L
private const val SLOW_WRITE_MS = 300L
private val selectAll = KeyPress(KeyName.A, setOf(KeyModifier.META))

class PasteCommandTest {
    private class FakeClipboard(
        var held: Transferable?,
        private val replaceFailure: String? = null,
    ) : SystemClipboard {
        val replaced = mutableListOf<String?>()

        override fun contents(): Transferable? = held

        override fun replace(contents: Transferable) {
            replaceFailure?.let { message -> error(message) }
            replaced += contents.getTransferData(DataFlavor.stringFlavor) as? String
            held = contents
        }
    }

    private val component = object : Component() {}
    private val focusedComponent = FocusFinder { FocusLookup.Found(component, node = null) }
    private val connectedClient = ClientLink { false }
    private val disconnectedClient = ClientLink { true }
    private val sentEvents = mutableListOf<KeyEvent>()
    private val keySteps =
        KeySteps(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {}),
        )
    private val workingKeys = PasteKeys(keySteps, KeySender(sentEvents::add, selectAll), pasteChord("Mac OS X"))
    private val failingKeys =
        PasteKeys(keySteps, KeySender({ error("Cannot post $PASTED_TEXT") }, selectAll), pasteChord("Mac OS X"))

    private fun paste(restore: Boolean = true): Command.Paste =
        Command.Paste(PASTED_TEXT, target = null, window = null, restore = restore)

    private fun commandOn(
        clipboard: SystemClipboard,
        keys: PasteKeys = workingKeys,
    ): PasteCommand = PasteCommand(focusedComponent, keys, ClipboardAccess(clipboard, TIMEOUT_MS))

    @Test
    fun `pastes the text with the paste chord and restores the clipboard`() {
        val clipboard = FakeClipboard(StringSelection(USER_TEXT))

        val outcome = commandOn(clipboard).handle(paste(), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Pasted(node = null, PASTED_TEXT.length)), outcome)
        assertEquals(listOf(PASTED_TEXT, USER_TEXT), clipboard.replaced)
        assertTrue(sentEvents.any { event -> event.keyCode == KeyEvent.VK_V && event.isMetaDown }, "$sentEvents")
    }

    @Test
    fun `restores the clipboard when the key step fails`() {
        val clipboard = FakeClipboard(StringSelection(USER_TEXT))

        val outcome = commandOn(clipboard, failingKeys).handle(paste(), connectedClient)

        assertInstanceOf(Outcome.Failure::class.java, outcome)
        assertEquals(listOf(PASTED_TEXT, USER_TEXT), clipboard.replaced)
    }

    @Test
    fun `restores the clipboard when the client disconnects`() {
        val clipboard = FakeClipboard(StringSelection(USER_TEXT))

        val outcome = commandOn(clipboard).handle(paste(), disconnectedClient)

        assertInstanceOf(Outcome.Failure::class.java, outcome)
        assertEquals(listOf(PASTED_TEXT, USER_TEXT), clipboard.replaced)
        assertEquals(emptyList<KeyEvent>(), sentEvents)
    }

    @Test
    fun `does not touch the clipboard when the snapshot is refused`() {
        val unreadable =
            object : Transferable {
                override fun getTransferDataFlavors() = arrayOf(DataFlavor.stringFlavor)

                override fun isDataFlavorSupported(flavor: DataFlavor) = true

                override fun getTransferData(flavor: DataFlavor): Any = error("owner went away")
            }
        val clipboard = FakeClipboard(unreadable)

        val outcome = commandOn(clipboard).handle(paste(), connectedClient)

        val error = (outcome as Outcome.Failure).error
        assertInstanceOf(AgentError.BadRequest::class.java, error)
        assertTrue(error.toString().contains("--no-restore"), "Error: $error")
        assertEquals(emptyList<String?>(), clipboard.replaced)
        assertEquals(emptyList<KeyEvent>(), sentEvents)
    }

    @Test
    fun `skips snapshot and restore when restore is off`() {
        val clipboard = FakeClipboard(StringSelection(USER_TEXT))

        val outcome = commandOn(clipboard).handle(paste(restore = false), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Pasted(node = null, PASTED_TEXT.length)), outcome)
        assertEquals(listOf(PASTED_TEXT), clipboard.replaced)
    }

    @Test
    fun `answers internal when the clipboard cannot be put back after a paste`() {
        val clipboard = RestoreFailingClipboard(StringSelection(USER_TEXT))

        val outcome = commandOn(clipboard).handle(paste(), connectedClient)

        val error = (outcome as Outcome.Failure).error
        assertInstanceOf(AgentError.Internal::class.java, error)
        assertTrue(error.toString().contains("was pasted"), "Error: $error")
    }

    @Test
    fun `never puts the text in an error`() {
        val outcomes =
            listOf(
                commandOn(FakeClipboard(StringSelection(USER_TEXT)), failingKeys).handle(paste(), connectedClient),
                commandOn(FakeClipboard(StringSelection(USER_TEXT))).handle(paste(), disconnectedClient),
                commandOn(FakeClipboard(null, replaceFailure = "Cannot hold $PASTED_TEXT"))
                    .handle(paste(), connectedClient),
                commandOn(RestoreFailingClipboard(StringSelection(USER_TEXT))).handle(paste(), connectedClient),
                PasteCommand(
                    { FocusLookup.Refused(AgentError.BadRequest("no focus")) },
                    workingKeys,
                    ClipboardAccess(FakeClipboard(null), TIMEOUT_MS),
                ).handle(paste(), connectedClient),
                commandOn(FakeClipboard(null)).handle(
                    Command.Paste(PASTED_TEXT.repeat(MAX_TYPE_UNITS), target = null, window = null, restore = true),
                    connectedClient,
                ),
            )

        outcomes.forEach { outcome ->
            val error = (outcome as Outcome.Failure).error
            assertFalse(error.toString().contains(PASTED_TEXT), "Error: $error")
        }
    }

    @Test
    fun `restores the clipboard only after a timed-out write settles`() {
        val clipboard = SlowWriteClipboard(StringSelection(USER_TEXT)) { Thread.sleep(SLOW_WRITE_MS) }
        val command = PasteCommand(focusedComponent, workingKeys, ClipboardAccess(clipboard, SHORT_TIMEOUT_MS))

        command.handle(paste(), connectedClient)
        clipboard.writeFinished.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)

        assertEquals(USER_TEXT, clipboard.heldText())
    }

    @Test
    fun `says the clipboard may hold the text when a timed-out write never settles`() {
        val releaseWrite = CountDownLatch(1)
        val clipboard = SlowWriteClipboard(StringSelection(USER_TEXT)) { releaseWrite.await() }
        val command = PasteCommand(focusedComponent, workingKeys, ClipboardAccess(clipboard, SHORT_TIMEOUT_MS))

        val outcome = command.handle(paste(), connectedClient)
        releaseWrite.countDown()

        val error = (outcome as Outcome.Failure).error
        assertInstanceOf(AgentError.Internal::class.java, error)
        assertTrue(error.toString().contains("may now hold the pasted text"), "Error: $error")
        assertFalse(error.toString().contains(PASTED_TEXT), "Error: $error")
        assertEquals(0, clipboard.restoreCount)
    }

    private class SlowWriteClipboard(
        @Volatile private var held: Transferable?,
        private val waitWhileWriting: () -> Unit,
    ) : SystemClipboard {
        val writeFinished = CountDownLatch(1)

        @Volatile
        var restoreCount = 0

        override fun contents(): Transferable? = held

        override fun replace(contents: Transferable) {
            if (contents.getTransferData(DataFlavor.stringFlavor) != PASTED_TEXT) {
                restoreCount += 1
                held = contents
                return
            }
            waitWhileWriting()
            held = contents
            writeFinished.countDown()
        }

        fun heldText(): String? = held?.getTransferData(DataFlavor.stringFlavor) as? String
    }

    private class RestoreFailingClipboard(
        private var held: Transferable?,
    ) : SystemClipboard {
        private var replaceCount = 0

        override fun contents(): Transferable? = held

        override fun replace(contents: Transferable) {
            replaceCount += 1
            check(replaceCount == 1) { "the clipboard is locked" }
            held = contents
        }
    }
}
