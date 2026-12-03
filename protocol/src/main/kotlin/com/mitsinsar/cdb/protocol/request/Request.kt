package com.mitsinsar.cdb.protocol.request

data class Request(
    val id: Long,
    val token: String,
    val protocolVersion: Int,
    val command: Command,
)
