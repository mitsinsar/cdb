package dev.cdb.agent.logs

internal fun interface LineFilter {
    fun isSkipped(): Boolean
}
