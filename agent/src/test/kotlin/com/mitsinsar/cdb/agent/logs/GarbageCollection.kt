package com.mitsinsar.cdb.agent.logs

import java.lang.ref.WeakReference

private const val COLLECTION_ATTEMPTS = 20

internal fun isCollected(reference: WeakReference<*>): Boolean {
    repeat(COLLECTION_ATTEMPTS) {
        if (reference.get() == null) return true
        System.gc()
    }
    return reference.get() == null
}

internal class HeldSink {
    val lines = mutableListOf<CapturedLine>()

    fun add(line: CapturedLine) {
        lines.add(line)
    }
}
