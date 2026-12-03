package com.mitsinsar.cdb.agent.window

import java.util.concurrent.TimeUnit

internal class FakeWindowClock {
    private var nanos = 0L
    val pauses = mutableListOf<Long>()

    val windowWaitClock =
        WindowWaitClock(
            nanoTime = { nanos },
            pause = { pauseMs ->
                pauses += pauseMs
                nanos += TimeUnit.MILLISECONDS.toNanos(pauseMs)
            },
        )
}
