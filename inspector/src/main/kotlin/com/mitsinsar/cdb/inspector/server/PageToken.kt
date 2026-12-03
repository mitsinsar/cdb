package com.mitsinsar.cdb.inspector.server

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private const val TOKEN_BYTES = 32

internal class PageToken private constructor(
    val text: String,
) {
    fun matches(given: String?): Boolean =
        given != null && MessageDigest.isEqual(text.toByteArray(), given.toByteArray())

    companion object {
        fun generate(random: SecureRandom): PageToken {
            val bytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
            return PageToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))
        }

        fun of(text: String): PageToken = PageToken(text)
    }
}
