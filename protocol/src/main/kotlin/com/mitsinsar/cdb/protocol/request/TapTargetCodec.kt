package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.double
import com.mitsinsar.cdb.protocol.codec.enumChoice
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.optionalInt
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val KIND_TEXT = "text"
private const val KIND_TAG = "tag"
private const val KIND_ROLE = "role"
private const val KIND_AT = "at"
private const val KIND_MARK = "mark"
private const val NUMBER_FIELD = "number"
private const val ELEMENT_FIELD = "element"
internal const val TARGET_FIELD = "target"
private const val ROLE_FIELD = "role"

internal fun TapTarget.toJsonObject(): JsonObject =
    when (this) {
        is TapTarget.ByText -> {
            jsonObject(
                KIND_FIELD to KIND_TEXT.toJson(),
                "text" to text.toJson(),
                "match" to match.wireName().toJson(),
                "index" to index?.toJson(),
                ROLE_FIELD to role?.toJson(),
            )
        }

        is TapTarget.ByTag -> {
            jsonObject(
                KIND_FIELD to KIND_TAG.toJson(),
                "tag" to tag.toJson(),
                "index" to index?.toJson(),
                ROLE_FIELD to role?.toJson(),
            )
        }

        is TapTarget.ByRole -> {
            jsonObject(KIND_FIELD to KIND_ROLE.toJson(), ROLE_FIELD to role.toJson(), "index" to index?.toJson())
        }

        is TapTarget.At -> {
            jsonObject(KIND_FIELD to KIND_AT.toJson(), "x" to x.toJson(), "y" to y.toJson())
        }

        is TapTarget.ByMark -> {
            jsonObject(
                KIND_FIELD to KIND_MARK.toJson(),
                NUMBER_FIELD to number.toJson(),
                ELEMENT_FIELD to element.toJsonObject(),
            )
        }
    }

internal fun FieldReader.readTapTarget(): TapTarget =
    when (val kind = string(KIND_FIELD)) {
        KIND_TEXT -> readTextTarget()
        KIND_TAG -> TapTarget.ByTag(string("tag"), optionalInt("index"), optionalRole())
        KIND_ROLE -> TapTarget.ByRole(role(), optionalInt("index"))
        KIND_AT -> TapTarget.At(double("x"), double("y"))
        KIND_MARK -> readMarkTarget()
        else -> TapTarget.At(0.0, 0.0).also { reject(KIND_FIELD, "has unknown tap target kind \"$kind\"") }
    }

private fun FieldReader.readTextTarget(): TapTarget.ByText {
    val target =
        TapTarget.ByText(
            string("text"),
            enumChoice("match", TextMatch.EXACT),
            optionalInt("index"),
            optionalRole(),
        )
    if (target.match == TextMatch.REGEX) patternProblem(target.text)?.let { problem -> reject("text", problem) }
    return target
}

private fun FieldReader.readMarkTarget(): TapTarget.ByMark {
    val number = int(NUMBER_FIELD)
    if (number < FIRST_MARK_NUMBER) reject(NUMBER_FIELD, "must be $FIRST_MARK_NUMBER or more")
    return TapTarget.ByMark(number, child(ELEMENT_FIELD).readMarkedElement())
}

private fun FieldReader.role(): String = string(ROLE_FIELD).also { role -> rejectBlankRole(role) }

private fun FieldReader.optionalRole(): String? = optionalString(ROLE_FIELD)?.also { role -> rejectBlankRole(role) }

private fun FieldReader.rejectBlankRole(role: String) {
    if (role.isBlank()) reject(ROLE_FIELD, "must not be blank")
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
