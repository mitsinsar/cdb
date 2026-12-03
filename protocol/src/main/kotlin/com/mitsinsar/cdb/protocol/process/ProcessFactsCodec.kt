package com.mitsinsar.cdb.protocol.process

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.long
import com.mitsinsar.cdb.protocol.codec.optionalLong
import com.mitsinsar.cdb.protocol.codec.optionalString
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val JAVA_VERSION_FIELD = "javaVersion"
private const val JAVA_VENDOR_FIELD = "javaVendor"
private const val VM_NAME_FIELD = "vmName"
private const val VM_VERSION_FIELD = "vmVersion"
private const val VM_VENDOR_FIELD = "vmVendor"
private const val OS_NAME_FIELD = "osName"
private const val OS_VERSION_FIELD = "osVersion"
private const val OS_ARCH_FIELD = "osArch"
private const val PROCESSORS_FIELD = "processors"
private const val START_TIME_FIELD = "startTimeMs"
private const val UPTIME_FIELD = "uptimeMs"
private const val TOTAL_FIELD = "totalMs"
private const val SAMPLE_CPU_FIELD = "sampleCpuNs"
private const val SAMPLE_WALL_FIELD = "sampleWallNs"
private const val COMPOSE_VERSION_FIELD = "version"
private const val SKIKO_VERSION_FIELD = "skikoVersion"
private const val MIN_PROCESSORS = 1

internal fun RuntimeFacts.toJsonObject(): JsonObject =
    jsonObject(
        JAVA_VERSION_FIELD to javaVersion?.toJson(),
        JAVA_VENDOR_FIELD to javaVendor?.toJson(),
        VM_NAME_FIELD to vmName?.toJson(),
        VM_VERSION_FIELD to vmVersion?.toJson(),
        VM_VENDOR_FIELD to vmVendor?.toJson(),
        OS_NAME_FIELD to osName?.toJson(),
        OS_VERSION_FIELD to osVersion?.toJson(),
        OS_ARCH_FIELD to osArch?.toJson(),
        PROCESSORS_FIELD to processors.toJson(),
        START_TIME_FIELD to startTimeMs.toJson(),
        UPTIME_FIELD to uptimeMs.toJson(),
    )

internal fun FieldReader.readRuntimeFacts(): RuntimeFacts {
    val facts =
        RuntimeFacts(
            javaVersion = optionalString(JAVA_VERSION_FIELD),
            javaVendor = optionalString(JAVA_VENDOR_FIELD),
            vmName = optionalString(VM_NAME_FIELD),
            vmVersion = optionalString(VM_VERSION_FIELD),
            vmVendor = optionalString(VM_VENDOR_FIELD),
            osName = optionalString(OS_NAME_FIELD),
            osVersion = optionalString(OS_VERSION_FIELD),
            osArch = optionalString(OS_ARCH_FIELD),
            processors = int(PROCESSORS_FIELD),
            startTimeMs = long(START_TIME_FIELD),
            uptimeMs = long(UPTIME_FIELD),
        )
    if (facts.processors < MIN_PROCESSORS) reject(PROCESSORS_FIELD, "must be at least $MIN_PROCESSORS")
    rejectNegative(UPTIME_FIELD, facts.uptimeMs)
    return facts
}

internal fun CpuSample.toJsonObject(): JsonObject =
    jsonObject(
        TOTAL_FIELD to totalMs?.toJson(),
        SAMPLE_CPU_FIELD to sampleCpuNs?.toJson(),
        SAMPLE_WALL_FIELD to sampleWallNs.toJson(),
    )

internal fun FieldReader.readCpuSample(): CpuSample {
    val sample =
        CpuSample(
            totalMs = optionalLong(TOTAL_FIELD),
            sampleCpuNs = optionalLong(SAMPLE_CPU_FIELD),
            sampleWallNs = long(SAMPLE_WALL_FIELD),
        )
    rejectNegative(TOTAL_FIELD, sample.totalMs ?: 0L)
    rejectNegative(SAMPLE_CPU_FIELD, sample.sampleCpuNs ?: 0L)
    if (sample.sampleWallNs < MIN_SAMPLE_WALL_NS) reject(SAMPLE_WALL_FIELD, "must be at least $MIN_SAMPLE_WALL_NS")
    return sample
}

internal fun ComposeVersions.toJsonObject(): JsonObject =
    jsonObject(COMPOSE_VERSION_FIELD to compose?.toJson(), SKIKO_VERSION_FIELD to skiko?.toJson())

internal fun FieldReader.readComposeVersions(): ComposeVersions =
    ComposeVersions(compose = optionalString(COMPOSE_VERSION_FIELD), skiko = optionalString(SKIKO_VERSION_FIELD))

internal fun FieldReader.rejectNegative(
    name: String,
    value: Long,
) {
    if (value < 0) reject(name, "must not be negative")
}
