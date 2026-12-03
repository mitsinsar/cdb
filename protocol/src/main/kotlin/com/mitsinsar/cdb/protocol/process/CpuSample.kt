package com.mitsinsar.cdb.protocol.process

const val MIN_SAMPLE_WALL_NS = 1L

data class CpuSample(
    val totalMs: Long?,
    val sampleCpuNs: Long?,
    val sampleWallNs: Long,
)
