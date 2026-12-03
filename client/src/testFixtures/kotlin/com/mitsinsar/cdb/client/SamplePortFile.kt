package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.discovery.PortFile

fun samplePortFile(
    pid: Long,
    name: String,
): PortFile =
    PortFile(
        pid = pid,
        port = 40_000 + pid.toInt(),
        token = "token-$pid",
        name = name,
        agentVersion = "0.1.0",
        protocolVersion = ProtocolVersion.CURRENT,
        startedAt = "2026-11-29T10:00:00Z",
    )
