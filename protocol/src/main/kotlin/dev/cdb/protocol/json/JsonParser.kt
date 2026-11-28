package dev.cdb.protocol.json

fun parseJson(text: String): JsonParseResult {
    val reader = JsonReader(JsonCursor(text))
    return try {
        JsonParseResult.Parsed(reader.readDocument())
    } catch (failure: JsonCursor.Failure) {
        JsonParseResult.Invalid(failure.reason, failure.offset)
    }
}
