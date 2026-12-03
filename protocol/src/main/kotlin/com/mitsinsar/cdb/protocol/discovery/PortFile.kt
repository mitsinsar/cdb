package com.mitsinsar.cdb.protocol.discovery

data class PortFile(
    val pid: Long,
    val port: Int,
    val token: String,
    val name: String,
    val agentVersion: String,
    val protocolVersion: Int,
    val startedAt: String,
    val launchId: String? = null,
    val isAttached: Boolean = false,
)
