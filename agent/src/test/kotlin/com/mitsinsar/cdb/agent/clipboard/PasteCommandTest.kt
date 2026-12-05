package com.mitsinsar.cdb.agent.clipboard

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.input.FocusFinder
import com.mitsinsar.cdb.agent.input.FocusLookup
import com.mitsinsar.cdb.agent.input.KeySender
import com.mitsinsar.cdb.agent.input.KeySteps
import com.mitsinsar.cdb.agent.input.MAX_TYPE_UNITS
import com.mitsinsar.cdb.agent.input.RecompositionWait
import com.mitsinsar.cdb.agent.input.pasteChord
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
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

private const val PASTED_TEXT = "hunter2"
private const val USER_TEXT = "the user's own text"
private const val TIMEOUT_MS = 2_000L
private const val SCROLLED_STEPS = 3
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
    ): PasteCommand = PasteCommand(focusedComponent, keys, ClipboardAccess(clipboard, TimedClipboardWait(TIMEOUT_MS)))

    @Test
    fun `pastes the text with the paste chord and restores the clipboard`() {
        val clipboard = FakeClipboard(StringSelection(USER_TEXT))

        val outcome = commandOn(clipboard).handle(paste(), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Pasted(node = null, PASTED_TEXT.length)), outcome)
        assertEquals(listOf(PASTED_TEXT, USER_TEXT), clipboard.replaced)
        assertTrue(sentEvents.any { event -> event.keyCode == KeyEvent.VK_V && event.isMetaDown }, "$sentEvents")
    }

    @Test
    fun `reports the steps scrolled to reach the element`() {
        val scrolledTo = FocusFinder { FocusLookup.Found(component, node = null, SCROLLED_STEPS) }
        val access = ClipboardAccess(FakeClipboard(StringSelection(USER_TEXT)), TimedClipboardWait(TIMEOUT_MS))

        val outcome = PasteCommand(scrolledTo, workingKeys, access).handle(paste(), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Pasted(node = null, PASTED_TEXT.length, SCROLLED_STEPS)), outcome)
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
                    ClipboardAccess(FakeClipboard(null), TimedClipboardWait(TIMEOUT_MS)),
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
        val clipboard = GatedWriteClipboard(StringSelection(USER_TEXT), PASTED_TEXT)
        val wait = GatedWriteWait(clipboard, onWriteWaitedAgain = clipboard::releaseWrite)
        val access = ClipboardAccess(clipboard, wait)

        val outcome = PasteCommand(focusedComponent, workingKeys, access).handle(paste(), connectedClient)
        clipboard.releaseWriteAndAwaitIt()

        assertEquals(Outcome.Failure(AgentError.Timeout(access.timeoutMessage)), outcome)
        assertEquals(USER_TEXT, clipboard.heldText())
        assertEquals(1, clipboard.restoreCount)
    }

    @Test
    fun `says the clipboard may hold the text when a timed-out write never settles`() {
        val clipboard = GatedWriteClipboard(StringSelection(USER_TEXT), PASTED_TEXT)
        val access = ClipboardAccess(clipboard, GatedWriteWait(clipboard, onWriteWaitedAgain = {}))

        val outcome = PasteCommand(focusedComponent, workingKeys, access).handle(paste(), connectedClient)
        clipboard.releaseWriteAndAwaitIt()

        val error = (outcome as Outcome.Failure).error
        assertInstanceOf(AgentError.Internal::class.java, error)
        assertTrue(error.toString().contains("may now hold the pasted text"), "Error: $error")
        assertTrue(error.toString().contains("within ${access.timeoutMs * 2} ms"), "Error: $error")
        assertTrue(error.toString().contains("Check the clipboard before pasting"), "Error: $error")
        assertFalse(error.toString().contains(PASTED_TEXT), "Error: $error")
        assertEquals(0, clipboard.restoreCount)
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
