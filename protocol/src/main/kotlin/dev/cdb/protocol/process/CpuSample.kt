package dev.cdb.protocol.process

data class CpuSample(
    val totalMs: Long?,
    val sampleCpuNs: Long?,
    val sampleWallNs: Long,
)
