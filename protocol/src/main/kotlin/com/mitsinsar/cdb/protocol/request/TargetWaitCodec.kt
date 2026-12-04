package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.optionalLong
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonValue

internal const val TARGET_WAIT_FIELD = "targetWaitMs"

internal fun Long.toTargetWaitJson(): JsonValue? = takeIf { waitMs -> waitMs > 0 }?.toJson()

internal fun FieldReader.readTargetWaitMs(): Long {
    val waitMs = optionalLong(TARGET_WAIT_FIELD) ?: return 0L
    if (waitMs in 0..TARGET_WAIT_MAX_MS) return waitMs
    reject(TARGET_WAIT_FIELD, "must be between 0 and $TARGET_WAIT_MAX_MS")
    return 0L
}
