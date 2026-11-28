package dev.cdb.protocol.codec

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.parseJson

internal fun <T> decodeObject(
    line: String,
    read: (FieldReader) -> T,
): DecodeResult<T> =
    when (val parsed = parseJson(line)) {
        is JsonParseResult.Invalid -> DecodeResult.Rejected("invalid JSON at offset ${parsed.offset}: ${parsed.reason}")
        is JsonParseResult.Parsed -> readFields(parsed.value, read)
    }

private fun <T> readFields(
    value: JsonValue,
    read: (FieldReader) -> T,
): DecodeResult<T> {
    if (value !is JsonObject) return DecodeResult.Rejected("expected a JSON object")
    val rejection = Rejection()
    val result = read(FieldReader(value, "", rejection))
    val reason = rejection.reason ?: return DecodeResult.Decoded(result)
    return DecodeResult.Rejected(reason)
}
