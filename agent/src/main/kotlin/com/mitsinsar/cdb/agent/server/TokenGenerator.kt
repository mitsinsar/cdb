package com.mitsinsar.cdb.agent.server

import java.security.SecureRandom

internal const val TOKEN_BYTES = 32

internal object TokenGenerator {
    fun generate(): String {
        val bytes = ByteArray(TOKEN_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }
}
