package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.enumChoice
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.NodeState

private const val KIND_EXISTS = "exists"
private const val KIND_GONE = "gone"
private const val KIND_VALUE = "value"
private const val KIND_STATE = "state"
private const val TEXT_FIELD = "text"
private const val MATCH_FIELD = "match"
private const val STATE_FIELD = "state"
private const val IS_EXPECTED_FIELD = "isExpected"

internal fun ElementCheck.toJsonObject(): JsonObject =
    when (this) {
        ElementCheck.Exists -> jsonObject(KIND_FIELD to KIND_EXISTS.toJson())
        ElementCheck.Gone -> jsonObject(KIND_FIELD to KIND_GONE.toJson())
        is ElementCheck.HasValue -> valueJson()
        is ElementCheck.HasState -> stateJson()
    }

internal fun FieldReader.readCheck(field: String): ElementCheck {
    val reader = child(field)
    return when (val kind = reader.string(KIND_FIELD)) {
        KIND_EXISTS -> ElementCheck.Exists
        KIND_GONE -> ElementCheck.Gone
        KIND_VALUE -> reader.readValueCheck()
        KIND_STATE -> reader.readStateCheck()
        else -> ElementCheck.Exists.also { reader.reject(KIND_FIELD, "has unknown check kind \"$kind\"") }
    }
}

private fun ElementCheck.HasValue.valueJson(): JsonObject =
    jsonObject(KIND_FIELD to KIND_VALUE.toJson(), TEXT_FIELD to text.toJson(), MATCH_FIELD to match.wireName().toJson())

private fun ElementCheck.HasState.stateJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_STATE.toJson(),
        STATE_FIELD to state.wireName().toJson(),
        IS_EXPECTED_FIELD to isExpected.toJson(),
    )

private fun FieldReader.readValueCheck(): ElementCheck.HasValue {
    val check = ElementCheck.HasValue(string(TEXT_FIELD), enumChoice(MATCH_FIELD, TextMatch.EXACT))
    if (check.match == TextMatch.REGEX) patternProblem(check.text)?.let { problem -> reject(TEXT_FIELD, problem) }
    return check
}

private fun FieldReader.readStateCheck(): ElementCheck.HasState =
    ElementCheck.HasState(enumChoice(STATE_FIELD, NodeState.ENABLED), boolean(IS_EXPECTED_FIELD))
