package com.mitsinsar.cdb.cli.progress

internal interface ProgressHost {
    fun nowMs(): Long

    fun everySecond(action: () -> Unit): AutoCloseable

    fun onInterrupt(action: () -> Unit): AutoCloseable
}
