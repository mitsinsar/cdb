package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalChild
import dev.cdb.protocol.codec.optionalInt
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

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
