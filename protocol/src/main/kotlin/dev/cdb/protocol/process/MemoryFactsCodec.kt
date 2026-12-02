package dev.cdb.protocol.process

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.optionalLong
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

private const val HEAP_FIELD = "heap"
private const val NON_HEAP_FIELD = "nonHeap"
private const val USED_FIELD = "usedBytes"
private const val COMMITTED_FIELD = "committedBytes"
private const val MAX_FIELD = "maxBytes"

internal fun MemoryFacts.toJsonObject(): JsonObject =
    jsonObject(HEAP_FIELD to heap.toJsonObject(), NON_HEAP_FIELD to nonHeap.toJsonObject())

internal fun FieldReader.readMemoryFacts(): MemoryFacts =
    MemoryFacts(heap = child(HEAP_FIELD).readMemoryUse(), nonHeap = child(NON_HEAP_FIELD).readMemoryUse())

private fun MemoryUse.toJsonObject(): JsonObject =
    jsonObject(
        USED_FIELD to usedBytes.toJson(),
        COMMITTED_FIELD to committedBytes.toJson(),
        MAX_FIELD to maxBytes?.toJson(),
    )

private fun FieldReader.readMemoryUse(): MemoryUse {
    val use = MemoryUse(long(USED_FIELD), long(COMMITTED_FIELD), optionalLong(MAX_FIELD))
    rejectNegative(USED_FIELD, use.usedBytes)
    rejectNegative(COMMITTED_FIELD, use.committedBytes)
    rejectNegative(MAX_FIELD, use.maxBytes ?: 0L)
    return use
}
