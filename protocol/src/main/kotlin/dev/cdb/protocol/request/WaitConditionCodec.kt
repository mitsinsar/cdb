package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

private const val KIND_APPEARS = "appears"
private const val KIND_GONE = "gone"
private const val KIND_CHANGES = "changes"
private const val KIND_IDLE = "idle"
private const val TARGET_FIELD = "target"

internal fun WaitCondition.toJsonObject(): JsonObject =
    when (this) {
        is WaitCondition.Appears -> targetJson(KIND_APPEARS, target)
        is WaitCondition.Gone -> targetJson(KIND_GONE, target)
        is WaitCondition.Changes -> targetJson(KIND_CHANGES, target)
        WaitCondition.Idle -> jsonObject(KIND_FIELD to KIND_IDLE.toJson())
    }

internal fun FieldReader.readWaitCondition(): WaitCondition =
    when (val kind = string(KIND_FIELD)) {
        KIND_APPEARS -> WaitCondition.Appears(readElementTarget())
        KIND_GONE -> WaitCondition.Gone(readElementTarget())
        KIND_CHANGES -> WaitCondition.Changes(readElementTarget())
        KIND_IDLE -> WaitCondition.Idle
        else -> WaitCondition.Idle.also { reject(KIND_FIELD, "has unknown wait condition \"$kind\"") }
    }

private fun targetJson(
    kind: String,
    target: TapTarget,
): JsonObject = jsonObject(KIND_FIELD to kind.toJson(), TARGET_FIELD to target.toJsonObject())

private fun FieldReader.readElementTarget(): TapTarget {
    val target = child(TARGET_FIELD).readTapTarget()
    if (target is TapTarget.At) reject(TARGET_FIELD, "must name an element by text or tag, not coordinates")
    return target
}
