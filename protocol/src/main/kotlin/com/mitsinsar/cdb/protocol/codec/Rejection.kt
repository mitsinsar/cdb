package com.mitsinsar.cdb.protocol.codec

internal class Rejection {
    var reason: String? = null
        private set

    fun record(newReason: String) {
        if (reason == null) reason = newReason
    }
}
