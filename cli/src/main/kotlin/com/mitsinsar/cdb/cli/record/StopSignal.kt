package com.mitsinsar.cdb.cli.record

import java.util.concurrent.atomic.AtomicBoolean

internal class StopSignal {
    private val requested = AtomicBoolean(false)

    val isRequested: Boolean get() = requested.get()

    fun request() {
        requested.set(true)
    }
}
