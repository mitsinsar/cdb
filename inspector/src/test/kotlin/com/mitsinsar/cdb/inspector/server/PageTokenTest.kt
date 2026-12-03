package com.mitsinsar.cdb.inspector.server

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.security.SecureRandom

class PageTokenTest {
    @Test
    fun `makes forty-three url-safe characters`() {
        val token = PageToken.generate(SecureRandom())

        assertTrue(Regex("[A-Za-z0-9_-]{43}").matches(token.text), token.text)
    }

    @Test
    fun `matches only the same text`() {
        val token = PageToken.of("known-token")

        assertTrue(token.matches("known-token"))
        assertFalse(token.matches("known-tokem"))
        assertFalse(token.matches(null))
    }
}
