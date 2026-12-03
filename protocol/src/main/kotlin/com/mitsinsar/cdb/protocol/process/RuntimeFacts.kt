package com.mitsinsar.cdb.protocol.process

data class RuntimeFacts(
    val javaVersion: String?,
    val javaVendor: String?,
    val vmName: String?,
    val vmVersion: String?,
    val vmVendor: String?,
    val osName: String?,
    val osVersion: String?,
    val osArch: String?,
    val processors: Int,
    val startTimeMs: Long,
    val uptimeMs: Long,
)
