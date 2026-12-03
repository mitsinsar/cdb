package com.mitsinsar.cdb.cli.attach

internal class FakeClock {
    var nowMs: Long = 0L
        private set

    var pauseCount: Int = 0
        private set

    fun now(): Long = nowMs

    fun pause(millis: Long) {
        pauseCount++
        nowMs += millis
    }
}
