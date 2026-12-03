package com.mitsinsar.cdb.protocol.process

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalLong
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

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
