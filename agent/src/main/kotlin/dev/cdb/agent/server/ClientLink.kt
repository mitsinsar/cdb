package dev.cdb.agent.server

internal fun interface ClientLink {
    fun hasDisconnected(): Boolean
}
