package com.mitsinsar.cdb.agent

import java.util.concurrent.atomic.AtomicBoolean

internal class StartClaim {
    private val isClaimed = AtomicBoolean(false)

    fun claim(): Boolean = isClaimed.compareAndSet(false, true)

    fun release() = isClaimed.set(false)
}
