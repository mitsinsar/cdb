package com.mitsinsar.cdb.cli

import java.util.concurrent.TimeUnit

internal fun monotonicMillis(): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime())
