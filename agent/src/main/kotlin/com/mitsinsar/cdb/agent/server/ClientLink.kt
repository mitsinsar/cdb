package com.mitsinsar.cdb.agent.server

internal fun interface ClientLink {
    fun hasDisconnected(): Boolean
}
