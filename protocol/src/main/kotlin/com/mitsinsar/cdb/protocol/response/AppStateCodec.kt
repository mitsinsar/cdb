package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalChild
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonValue

private const val FAILURE_THREW = "threw"
private const val FAILURE_TIMED_OUT = "timedOut"
private const val FAILURE_TOO_LARGE = "tooLarge"
private const val FAILURE_TOO_DEEP = "tooDeep"
private const val FAILURE_TOO_LONG = "tooLong"

private const val NAME_FIELD = "name"
private const val VALUE_FIELD = "value"
private const val FAILURE_FIELD = "failure"
private const val EXCEPTION_FIELD = "exception"
private const val TIMEOUT_MS_FIELD = "timeoutMs"
private const val MAX_VALUES_FIELD = "maxValues"
private const val MAX_DEPTH_FIELD = "maxDepth"
private const val MAX_CHARACTERS_FIELD = "maxCharacters"

internal fun AppState.toStateJson(): JsonObject =
    when (this) {
        is AppState.Read -> jsonObject(NAME_FIELD to name.toJson(), VALUE_FIELD to value)
        is AppState.Failed -> jsonObject(NAME_FIELD to name.toJson(), FAILURE_FIELD to failure.toFailureJson())
    }

internal fun FieldReader.readAppState(): AppState {
    val name = string(NAME_FIELD)
    val failure = optionalChild(FAILURE_FIELD)?.readStateFailure() ?: return AppState.Read(name, stateValue())
    return AppState.Failed(name, failure)
}

private fun StateFailure.toFailureJson(): JsonObject =
    when (this) {
        is StateFailure.Threw -> failureJson(FAILURE_THREW, EXCEPTION_FIELD to exception.toJson())
        is StateFailure.TimedOut -> failureJson(FAILURE_TIMED_OUT, TIMEOUT_MS_FIELD to timeoutMs.toJson())
        is StateFailure.TooLarge -> failureJson(FAILURE_TOO_LARGE, MAX_VALUES_FIELD to maxValues.toJson())
        is StateFailure.TooDeep -> failureJson(FAILURE_TOO_DEEP, MAX_DEPTH_FIELD to maxDepth.toJson())
        is StateFailure.TooLong -> failureJson(FAILURE_TOO_LONG, MAX_CHARACTERS_FIELD to maxCharacters.toJson())
    }

private fun failureJson(
    kind: String,
    detail: Pair<String, JsonValue>,
): JsonObject = jsonObject(KIND_FIELD to kind.toJson(), detail)

private fun FieldReader.stateValue(): JsonValue = optional(VALUE_FIELD, "a JSON value") { value -> value } ?: JsonNull

private fun FieldReader.readStateFailure(): StateFailure =
    when (val kind = string(KIND_FIELD)) {
        FAILURE_THREW -> StateFailure.Threw(string(EXCEPTION_FIELD))
        FAILURE_TIMED_OUT -> StateFailure.TimedOut(long(TIMEOUT_MS_FIELD))
        FAILURE_TOO_LARGE -> StateFailure.TooLarge(int(MAX_VALUES_FIELD))
        FAILURE_TOO_DEEP -> StateFailure.TooDeep(int(MAX_DEPTH_FIELD))
        FAILURE_TOO_LONG -> StateFailure.TooLong(int(MAX_CHARACTERS_FIELD))
        else -> StateFailure.Threw(kind).also { reject(KIND_FIELD, "has unknown state failure \"$kind\"") }
    }
