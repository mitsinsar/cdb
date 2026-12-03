package com.mitsinsar.cdb.agent.wait

internal fun interface WaitClock {
    fun nowNanos(): Long
}
