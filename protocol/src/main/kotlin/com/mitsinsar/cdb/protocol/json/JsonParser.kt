package com.mitsinsar.cdb.protocol.json

fun parseJson(text: String): JsonParseResult =
    when (val outcome = JsonReader(JsonCursor(text)).readDocument()) {
        is ReadOutcome.Read -> JsonParseResult.Parsed(outcome.value)
        is ReadOutcome.Failed -> JsonParseResult.Invalid(outcome.reason, outcome.offset)
    }
