package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.tree.readUiNode
import com.mitsinsar.cdb.protocol.tree.toJsonObject

private const val KIND_FOUND = "found"
private const val KIND_GONE = "gone"
private const val KIND_CHANGED = "changed"
private const val KIND_IDLE = "idle"
private const val NODE_FIELD = "node"

internal fun WaitOutcome.toJsonObject(): JsonObject =
    when (this) {
        is WaitOutcome.Found -> jsonObject(KIND_FIELD to KIND_FOUND.toJson(), NODE_FIELD to node.toJsonObject())
        WaitOutcome.Gone -> jsonObject(KIND_FIELD to KIND_GONE.toJson())
        is WaitOutcome.Changed -> jsonObject(KIND_FIELD to KIND_CHANGED.toJson(), NODE_FIELD to node.toJsonObject())
        WaitOutcome.Idle -> jsonObject(KIND_FIELD to KIND_IDLE.toJson())
    }

internal fun FieldReader.readWaitOutcome(): WaitOutcome =
    when (val kind = string(KIND_FIELD)) {
        KIND_FOUND -> WaitOutcome.Found(child(NODE_FIELD).readUiNode())
        KIND_GONE -> WaitOutcome.Gone
        KIND_CHANGED -> WaitOutcome.Changed(child(NODE_FIELD).readUiNode())
        KIND_IDLE -> WaitOutcome.Idle
        else -> WaitOutcome.Idle.also { reject(KIND_FIELD, "has unknown wait outcome \"$kind\"") }
    }
