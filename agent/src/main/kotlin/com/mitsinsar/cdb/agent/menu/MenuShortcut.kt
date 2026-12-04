package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.input.keyCodeOf
import com.mitsinsar.cdb.agent.input.modifierKeyOf
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.wireText
import java.awt.event.KeyEvent

private const val SPEC_SEPARATOR = "+"

internal fun shortcutText(
    keyCode: Int,
    modifiers: Int,
): String {
    val keyText = keyNameOf(keyCode)?.wireText() ?: jdkKeyText(keyCode)
    val modifierTexts = heldModifiers(modifiers).map { modifier -> modifier.wireName() }
    return (modifierTexts + keyText).joinToString(SPEC_SEPARATOR)
}

internal fun isRoutableShortcut(keyCode: Int): Boolean = keyNameOf(keyCode) != null

internal fun shortcutKeyPress(
    keyCode: Int,
    modifiers: Int,
): KeyPress? {
    val keyName = keyNameOf(keyCode) ?: return null
    return KeyPress(keyName, heldModifiers(modifiers).toSet())
}

private fun jdkKeyText(keyCode: Int): String =
    punctuationKeyTexts[keyCode] ?: KeyEvent.getKeyText(keyCode).lowercase().replace(" ", "")

private fun keyNameOf(keyCode: Int): KeyName? = KeyName.entries.firstOrNull { key -> keyCodeOf(key) == keyCode }

private fun heldModifiers(modifiers: Int): List<KeyModifier> =
    KeyModifier.entries.filter { modifier -> modifiers and modifierKeyOf(modifier).downMask != 0 }

// KeyEvent.getKeyText answers with the bare symbol once the AWT toolkit is initialised, and with the word before.
private val punctuationKeyTexts: Map<Int, String> =
    mapOf(
        KeyEvent.VK_COMMA to "comma",
        KeyEvent.VK_PERIOD to "period",
        KeyEvent.VK_SLASH to "slash",
        KeyEvent.VK_BACK_SLASH to "backslash",
        KeyEvent.VK_SEMICOLON to "semicolon",
        KeyEvent.VK_EQUALS to "equals",
        KeyEvent.VK_MINUS to "minus",
        KeyEvent.VK_PLUS to "plus",
        KeyEvent.VK_QUOTE to "quote",
        KeyEvent.VK_BACK_QUOTE to "backquote",
        KeyEvent.VK_OPEN_BRACKET to "openbracket",
        KeyEvent.VK_CLOSE_BRACKET to "closebracket",
    )
