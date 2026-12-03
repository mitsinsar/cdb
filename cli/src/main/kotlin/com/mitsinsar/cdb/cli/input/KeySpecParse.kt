package com.mitsinsar.cdb.cli.input

import com.mitsinsar.cdb.cli.KeySpecText
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.wireText

private const val PART_SEPARATOR = "+"

private val modifierAliases: Map<String, KeyModifier> =
    mapOf(
        "cmd" to KeyModifier.META,
        "command" to KeyModifier.META,
        "option" to KeyModifier.ALT,
        "opt" to KeyModifier.ALT,
        "control" to KeyModifier.CTRL,
    )

private val keyAliases: Map<String, KeyName> = mapOf("return" to KeyName.ENTER, "esc" to KeyName.ESCAPE)

private val modifiersByName: Map<String, KeyModifier> =
    KeyModifier.entries.associateBy { modifier -> modifier.wireName() } + modifierAliases

private val keysByName: Map<String, KeyName> = KeyName.entries.associateBy { key -> key.wireText() } + keyAliases

sealed interface KeySpecParse {
    data class Parsed(
        val keyPress: KeyPress,
    ) : KeySpecParse

    data class Invalid(
        val reason: String,
    ) : KeySpecParse
}

fun parseKeySpec(text: String): KeySpecParse {
    if (text.isEmpty()) return KeySpecParse.Invalid(KeySpecText.EMPTY_KEY_SPEC)
    val parts = text.lowercase().split(PART_SEPARATOR)
    if (parts.any { part -> part.isEmpty() }) return KeySpecParse.Invalid(KeySpecText.emptyKeyPart(text))
    val modifierNames = parts.dropLast(1)
    val unknownModifier = modifierNames.firstOrNull { name -> name !in modifiersByName }
    if (unknownModifier != null) {
        return KeySpecParse.Invalid(KeySpecText.unknownModifier(unknownModifier, modifiersByName.keys.toList()))
    }
    val keyName = parts.last()
    val key = keysByName[keyName]
    if (key == null) return KeySpecParse.Invalid(KeySpecText.unknownKey(keyName, keysByName.keys.toList()))
    return KeySpecParse.Parsed(KeyPress(key, modifierNames.map(modifiersByName::getValue).toSet()))
}
