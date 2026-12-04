package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.optionalLong
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonValue

internal const val TARGET_WAIT_FIELD = "targetWaitMs"

internal fun Long.toTargetWaitJson(): JsonValue? = takeIf { waitMs -> waitMs > NO_TARGET_WAIT_MS }?.toJson()

internal fun FieldReader.readTargetWaitMs(): Long {
    val waitMs = optionalLong(TARGET_WAIT_FIELD) ?: return NO_TARGET_WAIT_MS
    if (waitMs in NO_TARGET_WAIT_MS..TARGET_WAIT_MAX_MS) return waitMs
    reject(TARGET_WAIT_FIELD, "must be between $NO_TARGET_WAIT_MS and $TARGET_WAIT_MAX_MS")
    return NO_TARGET_WAIT_MS
}
