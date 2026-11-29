package dev.cdb.agent.input

import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import java.awt.Component
import java.awt.event.KeyEvent

private const val NO_MODIFIERS = 0
private const val NEWLINE = '\n'
private const val TAB = '\t'

// AWT's KeyboardFocusManager retargets a key event posted to the event queue at the focus owner, and drops it when
// there is none, as while the app is not the active application. Dispatching straight to the component skips that
// retargeting and reaches Compose's key listeners; checked on Compose Desktop 1.5.12 and 1.12.2.
internal fun dispatchToComponent(event: KeyEvent) {
    event.component.dispatchEvent(event)
}

internal class KeySender(
    private val sendEvent: (KeyEvent) -> Unit,
    private val selectAllChord: KeyPress,
) {
    fun typeText(
        component: Component,
        text: String,
    ) {
        text.forEach { character -> typeCharacter(component, character) }
    }

    fun selectAll(component: Component) {
        press(component, selectAllChord)
    }

    fun press(
        component: Component,
        keyPress: KeyPress,
    ) {
        holdThenRelease(component, heldKeysOf(keyPress)) { typeWhileHeld(component, keyPress) }
    }

    private fun typeCharacter(
        component: Component,
        character: Char,
    ) {
        when (character) {
            NEWLINE -> press(component, KeyPress(KeyName.ENTER))
            TAB -> press(component, KeyPress(KeyName.TAB))
            else -> sendEvent(typedEvent(component, character))
        }
    }

    // Each key is released in a finally, so a failure part-way never leaves a key or modifier held in the app.
    private fun holdThenRelease(
        component: Component,
        keys: List<HeldKey>,
        whileHeld: () -> Unit,
    ) {
        val key = keys.firstOrNull() ?: return whileHeld()
        sendEvent(keyEvent(component, KeyEvent.KEY_PRESSED, key.pressed))
        try {
            holdThenRelease(component, keys.drop(1), whileHeld)
        } finally {
            sendEvent(keyEvent(component, KeyEvent.KEY_RELEASED, key.released))
        }
    }

    private fun typeWhileHeld(
        component: Component,
        keyPress: KeyPress,
    ) {
        val character = typedCharacterOf(keyPress) ?: return
        sendEvent(typedEvent(component, character))
    }

    private fun heldKeysOf(keyPress: KeyPress): List<HeldKey> {
        val modifierKeys = keyPress.modifiers.sorted().map(::modifierKeyOf)
        val heldModifiers =
            modifierKeys.mapIndexed { index, modifierKey ->
                val maskBefore = combinedMask(modifierKeys.take(index))
                HeldKey(
                    pressed = KeyStroke(modifierKey.keyCode, maskBefore or modifierKey.downMask),
                    released = KeyStroke(modifierKey.keyCode, maskBefore),
                )
            }
        val mainKey = KeyStroke(keyCodeOf(keyPress.key), combinedMask(modifierKeys))
        return heldModifiers + HeldKey(pressed = mainKey, released = mainKey)
    }

    private fun combinedMask(modifierKeys: List<ModifierKey>): Int =
        modifierKeys.fold(NO_MODIFIERS) { mask, modifierKey -> mask or modifierKey.downMask }

    private fun typedEvent(
        component: Component,
        character: Char,
    ): KeyEvent =
        KeyEvent(
            component,
            KeyEvent.KEY_TYPED,
            System.currentTimeMillis(),
            NO_MODIFIERS,
            KeyEvent.VK_UNDEFINED,
            character,
        )

    private fun keyEvent(
        component: Component,
        eventId: Int,
        stroke: KeyStroke,
    ): KeyEvent =
        KeyEvent(
            component,
            eventId,
            System.currentTimeMillis(),
            stroke.modifiers,
            stroke.keyCode,
            KeyEvent.CHAR_UNDEFINED,
        )

    private data class KeyStroke(
        val keyCode: Int,
        val modifiers: Int,
    )

    private data class HeldKey(
        val pressed: KeyStroke,
        val released: KeyStroke,
    )
}
