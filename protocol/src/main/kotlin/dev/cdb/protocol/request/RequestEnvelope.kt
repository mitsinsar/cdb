package dev.cdb.protocol.request

data class RequestEnvelope(
    val id: Long,
    val token: String,
    val protocolVersion: Int,
)
