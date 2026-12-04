package com.mitsinsar.cdb.protocol.codec

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue

internal fun FieldReader.optionalStringLists(name: String): List<List<String>>? =
    optional(name, "an array of arrays of strings", ::asTextLists)

private fun asTextLists(value: JsonValue): List<List<String>>? {
    val rows = (value as? JsonArray)?.items?.map { row -> asTextRow(row) } ?: return null
    return if (rows.all { row -> row != null }) rows.filterNotNull() else null
}

private fun asTextRow(value: JsonValue): List<String>? {
    val items = (value as? JsonArray)?.items ?: return null
    val texts = items.filterIsInstance<JsonString>().map { text -> text.value }
    return if (texts.size == items.size) texts else null
}
