package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.optionalInt
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonValue

internal const val SCROLLED_STEPS_FIELD = "scrolledSteps"

private const val NO_SCROLLED_STEPS = 0

internal fun Int.toScrolledStepsJson(): JsonValue? = takeIf { steps -> steps > NO_SCROLLED_STEPS }?.toJson()

internal fun FieldReader.readScrolledSteps(): Int {
    val steps = optionalInt(SCROLLED_STEPS_FIELD) ?: return NO_SCROLLED_STEPS
    if (steps >= NO_SCROLLED_STEPS) return steps
    reject(SCROLLED_STEPS_FIELD, "must not be negative")
    return NO_SCROLLED_STEPS
}
