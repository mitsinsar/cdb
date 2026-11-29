package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.double
import dev.cdb.protocol.codec.enumChoice
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalChild
import dev.cdb.protocol.codec.optionalInt
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonObject

private const val KIND_TEXT = "text"
private const val KIND_TAG = "tag"
private const val KIND_AT = "at"
internal const val TARGET_FIELD = "target"

internal fun TapTarget.toJsonObject(): JsonObject =
    when (this) {
        is TapTarget.ByText -> {
            jsonObject(
                KIND_FIELD to KIND_TEXT.toJson(),
                "text" to text.toJson(),
                "match" to match.wireName().toJson(),
                "index" to index?.toJson(),
            )
        }

        is TapTarget.ByTag -> {
            jsonObject(KIND_FIELD to KIND_TAG.toJson(), "tag" to tag.toJson(), "index" to index?.toJson())
        }

        is TapTarget.At -> {
            jsonObject(KIND_FIELD to KIND_AT.toJson(), "x" to x.toJson(), "y" to y.toJson())
        }
    }

internal fun FieldReader.readTapTarget(): TapTarget =
    when (val kind = string(KIND_FIELD)) {
        KIND_TEXT -> TapTarget.ByText(string("text"), enumChoice("match", TextMatch.EXACT), optionalInt("index"))
        KIND_TAG -> TapTarget.ByTag(string("tag"), optionalInt("index"))
        KIND_AT -> TapTarget.At(double("x"), double("y"))
        else -> TapTarget.At(0.0, 0.0).also { reject(KIND_FIELD, "has unknown tap target kind \"$kind\"") }
    }

internal fun FieldReader.readElementTarget(field: String = TARGET_FIELD): TapTarget =
    child(field).readTapTarget().rejectingCoordinates(this, field)

internal fun FieldReader.readOptionalElementTarget(field: String = TARGET_FIELD): TapTarget? =
    optionalChild(field)?.readTapTarget()?.rejectingCoordinates(this, field)

private fun TapTarget.rejectingCoordinates(
    reader: FieldReader,
    field: String,
): TapTarget {
    if (this is TapTarget.At) reader.reject(field, "must name an element by text or tag, not coordinates")
    return this
}
