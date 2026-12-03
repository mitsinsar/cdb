package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.optionalInt
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

internal const val WINDOW_FIELD = "window"

internal fun WindowSelector.toJsonObject(): JsonObject =
    when (this) {
        is WindowSelector.ByTitle -> jsonObject("title" to title.toJson())
        is WindowSelector.ByIndex -> jsonObject("index" to index.toJson())
    }

internal fun FieldReader.readOptionalWindow(): WindowSelector? {
    val selector = optionalChild(WINDOW_FIELD) ?: return null
    val title = selector.optionalString("title")
    if (title != null) return WindowSelector.ByTitle(title)
    val index = selector.optionalInt("index")
    if (index != null) return WindowSelector.ByIndex(index)
    reject(WINDOW_FIELD, "needs a title or an index")
    return null
}
