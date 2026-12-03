package com.mitsinsar.cdb.protocol.codec

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

private val NO_FIELDS = JsonObject(emptyMap())

internal fun FieldReader.child(name: String): FieldReader {
    val json = required(name, "an object", ::asObject) ?: NO_FIELDS
    return nested(name, json)
}

internal fun FieldReader.optionalChild(name: String): FieldReader? {
    val json = optional(name, "an object", ::asObject) ?: return null
    return nested(name, json)
}

internal fun FieldReader.children(name: String): List<FieldReader> {
    val objects = required(name, "an array of objects", ::asObjects) ?: return emptyList()
    return objects.mapIndexed { index, json -> nested("$name[$index]", json) }
}

internal fun FieldReader.optionalChildren(name: String): List<FieldReader> = childrenOrNull(name) ?: emptyList()

internal fun FieldReader.childrenOrNull(name: String): List<FieldReader>? {
    val objects = optional(name, "an array of objects", ::asObjects) ?: return null
    return objects.mapIndexed { index, json -> nested("$name[$index]", json) }
}

internal fun FieldReader.stringList(name: String): List<String> =
    required(name, "an array of strings", ::asTexts) ?: emptyList()

internal fun FieldReader.optionalStringList(name: String): List<String>? =
    optional(name, "an array of strings", ::asTexts)

private fun asObject(value: JsonValue): JsonObject? = value as? JsonObject

private fun asObjects(value: JsonValue): List<JsonObject>? {
    val items = (value as? JsonArray)?.items ?: return null
    val objects = items.filterIsInstance<JsonObject>()
    return if (objects.size == items.size) objects else null
}

private fun asTexts(value: JsonValue): List<String>? {
    val items = (value as? JsonArray)?.items ?: return null
    val texts = items.filterIsInstance<JsonString>().map { text -> text.value }
    return if (texts.size == items.size) texts else null
}
