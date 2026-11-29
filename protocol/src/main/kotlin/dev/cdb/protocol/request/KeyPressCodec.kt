package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalStringList
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonObject

private const val KEY_FIELD = "key"
private const val MODIFIERS_FIELD = "modifiers"
private const val DIGIT_PREFIX = "DIGIT_"

private val keyNames: Map<String, KeyName> = KeyName.entries.associateBy { key -> key.wireText() }
private val keyModifiers: Map<String, KeyModifier> = KeyModifier.entries.associateBy { modifier -> modifier.wireName() }

internal fun KeyPress.toJsonObject(): JsonObject =
    jsonObject(
        KEY_FIELD to key.wireText().toJson(),
        MODIFIERS_FIELD to
            modifiers
                .takeIf { present -> present.isNotEmpty() }
                ?.sortedBy { modifier -> modifier.ordinal }
                ?.map { modifier -> modifier.wireName().toJson() }
                ?.toJsonArray(),
    )

internal fun FieldReader.readKeyPress(): KeyPress = KeyPress(key = readKeyName(), modifiers = readKeyModifiers())

private fun KeyName.wireText(): String = name.removePrefix(DIGIT_PREFIX).lowercase()

private fun FieldReader.readKeyName(): KeyName {
    val text = string(KEY_FIELD)
    return keyNames[text] ?: KeyName.ENTER.also { reject(KEY_FIELD, "has unknown key \"$text\"") }
}

private fun FieldReader.readKeyModifiers(): Set<KeyModifier> =
    optionalStringList(MODIFIERS_FIELD).orEmpty().mapNotNull { text -> readKeyModifier(text) }.toSet()

private fun FieldReader.readKeyModifier(text: String): KeyModifier? =
    keyModifiers[text] ?: null.also { reject(MODIFIERS_FIELD, "has unknown modifier \"$text\"") }
