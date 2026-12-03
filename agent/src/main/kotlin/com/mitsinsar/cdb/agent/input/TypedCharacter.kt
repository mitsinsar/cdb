package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.wireText

private const val SPACE_CHARACTER = ' '
private val shortcutModifiers = setOf(KeyModifier.CTRL, KeyModifier.META, KeyModifier.ALT)
private val letterKeys = KeyName.A..KeyName.Z
private val digitKeys = KeyName.DIGIT_0..KeyName.DIGIT_9

// A real keyboard types a character for a printable key unless a shortcut modifier is held. A shifted digit is left
// out, because the character it types depends on the keyboard layout.
internal fun typedCharacterOf(keyPress: KeyPress): Char? {
    if (keyPress.modifiers.any { modifier -> modifier in shortcutModifiers }) return null
    val isShifted = KeyModifier.SHIFT in keyPress.modifiers
    return when {
        keyPress.key == KeyName.SPACE -> SPACE_CHARACTER
        keyPress.key in letterKeys -> letterOf(keyPress)
        keyPress.key in digitKeys && !isShifted -> keyPress.key.wireText().single()
        else -> null
    }
}

private fun letterOf(keyPress: KeyPress): Char {
    val upperCase = keyPress.key.name.single()
    if (KeyModifier.SHIFT in keyPress.modifiers) return upperCase
    return upperCase.lowercaseChar()
}
