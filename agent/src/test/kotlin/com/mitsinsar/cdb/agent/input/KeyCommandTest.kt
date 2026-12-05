package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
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
import org.junit.jupiter.api.Test
import java.awt.Component
import java.awt.event.KeyEvent

private val workShortcut = KeyPress(KeyName.DIGIT_3, setOf(KeyModifier.META))
private val saveShortcut = KeyPress(KeyName.S, setOf(KeyModifier.META))
private val selectAll = KeyPress(KeyName.A, setOf(KeyModifier.META))
private val workPath = listOf("View", "Work")
private val savePath = listOf("File", "Save")

class KeyCommandTest {
    private val component = object : Component() {}
    private val connectedClient = ClientLink { false }
    private val keySteps =
        KeySteps(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {}),
        )
    private val sentEvents = mutableListOf<KeyEvent>()
    private val keySender = KeySender(sentEvents::add, selectAll)
    private val actions = mutableListOf<String>()
    private val nothingFocused =
        FocusFinder { FocusLookup.Refused(AgentError.BadRequest(NO_FOCUS_TO_PRESS_MESSAGE)) }

    @Test
    fun `refuses a mixed list with nothing focused before pressing anything`() {
        val router = ShortcutRouter { _, _ -> KeyRouting.Routed(listOf(menuRoute(workPath), toFocus(saveShortcut))) }
        val command = KeyCommand(nothingFocused, keySteps, KeyInput(keySender, router))

        val outcome = command.handle(keyCommand(workShortcut, saveShortcut), connectedClient)

        assertEquals(Outcome.Failure(AgentError.BadRequest(NO_FOCUS_TO_PRESS_MESSAGE)), outcome)
        assertEquals(emptyList<String>(), actions)
        assertEquals(emptyList<KeyEvent>(), sentEvents)
    }

    @Test
    fun `reports the invoked menu items in press order`() {
        val router = ShortcutRouter { _, _ -> KeyRouting.Routed(listOf(menuRoute(workPath), menuRoute(savePath))) }
        val command = KeyCommand(nothingFocused, keySteps, KeyInput(keySender, router))

        val outcome = command.handle(keyCommand(workShortcut, saveShortcut), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Pressed(node = null, listOf(workPath, savePath))), outcome)
        assertEquals(listOf("click View > Work", "click File > Save"), actions)
    }

    @Test
    fun `refuses a routed key whose item was disabled after routing without clicking it`() {
        val disabledWork = menuRoute(workPath, isItemEnabled = { false })
        val router = ShortcutRouter { _, _ -> KeyRouting.Routed(listOf(disabledWork)) }
        val command = KeyCommand(nothingFocused, keySteps, KeyInput(keySender, router))

        val outcome = command.handle(keyCommand(workShortcut), connectedClient)

        assertEquals(Outcome.Failure(disabledRefusalOf(workPath)), outcome)
        assertEquals(emptyList<String>(), actions)
    }

    @Test
    fun `presses an unrouted key on the focused element`() {
        val router = ShortcutRouter { _, _ -> KeyRouting.Routed(listOf(toFocus(saveShortcut))) }
        val focused = FocusFinder { FocusLookup.Found(component, node = null) }
        val command = KeyCommand(focused, keySteps, KeyInput(keySender, router))

        val outcome = command.handle(keyCommand(saveShortcut), connectedClient)

        assertEquals(Outcome.Success(CommandResult.Pressed(node = null)), outcome)
        val pressedKeyCodes = sentEvents.filter { event -> event.id == KeyEvent.KEY_PRESSED }.map(KeyEvent::getKeyCode)
        assertEquals(listOf(KeyEvent.VK_META, KeyEvent.VK_S), pressedKeyCodes)
    }

    @Test
    fun `clicks the named element before routing the keys`() {
        val router =
            ShortcutRouter { _, _ ->
                actions += "route"
                KeyRouting.Routed(listOf(menuRoute(workPath)))
            }
        val clickingFinder =
            FocusFinder {
                actions += "click element"
                FocusLookup.Found(component, node = null)
            }
        val command = KeyCommand(clickingFinder, keySteps, KeyInput(keySender, router))

        command.handle(keyCommand(workShortcut).copy(target = exactText("Notes")), connectedClient)

        assertEquals(listOf("click element", "route", "click View > Work"), actions)
    }

    private fun keyCommand(vararg keys: KeyPress): Command.Key =
        Command.Key(keys.toList(), target = null, window = null)

    private fun menuRoute(
        path: List<String>,
        isItemEnabled: () -> Boolean = { true },
    ): KeyRoute =
        object : KeyRoute.ToMenuItem {
            override val path = path
            override val disabledRefusal = disabledRefusalOf(path)

            override fun isEnabled(): Boolean = isItemEnabled()

            override fun click() {
                actions += "click ${path.joinToString(" > ")}"
            }
        }

    private fun disabledRefusalOf(path: List<String>): AgentError =
        AgentError.BadRequest("\"${path.last()}\" is disabled")

    private fun toFocus(keyPress: KeyPress): KeyRoute = KeyRoute.ToFocusedElement(keyPress)
}
