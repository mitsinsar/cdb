package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.onShutdown
import java.util.concurrent.CountDownLatch

internal const val STOP_HOOK_THREAD_NAME = "cdb-inspect-stop"

internal fun awaitCtrlC() {
    val stopped = CountDownLatch(1)
    onShutdown(STOP_HOOK_THREAD_NAME) { stopped.countDown() }.use { stopped.await() }
}
