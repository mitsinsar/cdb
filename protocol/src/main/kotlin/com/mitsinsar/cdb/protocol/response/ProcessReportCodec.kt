package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.child
import com.mitsinsar.cdb.protocol.codec.childrenOrNull
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.process.readComposeVersions
import com.mitsinsar.cdb.protocol.process.readCpuSample
import com.mitsinsar.cdb.protocol.process.readMemoryFacts
import com.mitsinsar.cdb.protocol.process.readRuntimeFacts
import com.mitsinsar.cdb.protocol.process.readThreadCounts
import com.mitsinsar.cdb.protocol.process.readThreadSnapshot
import com.mitsinsar.cdb.protocol.process.toJsonObject

internal const val KIND_PROCESS = "process"

private const val RUNTIME_FIELD = "runtime"
private const val MEMORY_FIELD = "memory"
private const val THREADS_FIELD = "threads"
private const val CPU_FIELD = "cpu"
private const val COMPOSE_FIELD = "compose"
private const val THREAD_DUMP_FIELD = "threadDump"

internal fun CommandResult.ProcessReport.toProcessJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_PROCESS.toJson(),
        RUNTIME_FIELD to runtime.toJsonObject(),
        MEMORY_FIELD to memory.toJsonObject(),
        THREADS_FIELD to threads.toJsonObject(),
        CPU_FIELD to cpu.toJsonObject(),
        COMPOSE_FIELD to compose.toJsonObject(),
        THREAD_DUMP_FIELD to threadDump?.map { thread -> thread.toJsonObject() }?.toJsonArray(),
    )

internal fun FieldReader.readProcessReport(): CommandResult.ProcessReport =
    CommandResult.ProcessReport(
        runtime = child(RUNTIME_FIELD).readRuntimeFacts(),
        memory = child(MEMORY_FIELD).readMemoryFacts(),
        threads = child(THREADS_FIELD).readThreadCounts(),
        cpu = child(CPU_FIELD).readCpuSample(),
        compose = child(COMPOSE_FIELD).readComposeVersions(),
        threadDump = childrenOrNull(THREAD_DUMP_FIELD)?.map { reader -> reader.readThreadSnapshot() },
    )
