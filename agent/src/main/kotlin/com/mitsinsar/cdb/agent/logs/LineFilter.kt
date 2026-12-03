package com.mitsinsar.cdb.agent.logs

internal fun interface LineFilter {
    fun isSkipped(): Boolean
}
