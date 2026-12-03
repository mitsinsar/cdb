package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.CHECK_FIELD
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val KIND_APPEARS = "appears"
private const val KIND_GONE = "gone"
private const val KIND_CHANGES = "changes"
private const val KIND_IDLE = "idle"
private const val KIND_HOLDS = "holds"

internal fun WaitCondition.toJsonObject(): JsonObject =
    when (this) {
        is WaitCondition.Appears -> targetJson(KIND_APPEARS, target)
        is WaitCondition.Gone -> targetJson(KIND_GONE, target)
        is WaitCondition.Changes -> targetJson(KIND_CHANGES, target)
        is WaitCondition.Holds -> holdsJson()
        WaitCondition.Idle -> jsonObject(KIND_FIELD to KIND_IDLE.toJson())
    }

internal fun FieldReader.readWaitCondition(): WaitCondition =
    when (val kind = string(KIND_FIELD)) {
        KIND_APPEARS -> WaitCondition.Appears(readElementTarget())
        KIND_GONE -> WaitCondition.Gone(readElementTarget())
        KIND_CHANGES -> WaitCondition.Changes(readElementTarget())
        KIND_HOLDS -> readHolds()
        KIND_IDLE -> WaitCondition.Idle
        else -> WaitCondition.Idle.also { reject(KIND_FIELD, "has unknown wait condition \"$kind\"") }
    }

private fun targetJson(
    kind: String,
    target: TapTarget,
): JsonObject = jsonObject(KIND_FIELD to kind.toJson(), TARGET_FIELD to target.toJsonObject())

private fun WaitCondition.Holds.holdsJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_HOLDS.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        CHECK_FIELD to check.toJsonObject(),
    )

private fun FieldReader.readHolds(): WaitCondition.Holds =
    WaitCondition.Holds(readElementTarget(), readCheck(CHECK_FIELD).rejectingKeptForms(this))

private fun ElementCheck.rejectingKeptForms(reader: FieldReader): ElementCheck {
    val isKeptForm = this == ElementCheck.Exists || this == ElementCheck.Gone
    if (isKeptForm) reader.reject(CHECK_FIELD, "must be a value or state check; use appears or gone for existence")
    return this
}
