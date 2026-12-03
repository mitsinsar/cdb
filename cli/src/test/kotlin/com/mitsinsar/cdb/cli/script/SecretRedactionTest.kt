package com.mitsinsar.cdb.cli.script

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SecretRedactionTest {
    @Test
    fun `replaces a secret with its name`() {
        val redaction = SecretRedaction(mapOf("PASSWORD" to "s3cret"))

        val text = redaction.redact("No element \"s3cret\"; typed s3cret.")

        assertEquals("No element \"\${PASSWORD}\"; typed \${PASSWORD}.", text)
    }

    @Test
    fun `replaces the longer secret first`() {
        val redaction = SecretRedaction(mapOf("PIN" to "42", "TOKEN" to "abc42xyz"))

        val text = redaction.redact("token abc42xyz, pin 42")

        assertEquals("token \${TOKEN}, pin \${PIN}", text)
    }

    @Test
    fun `replaces both of two overlapping secrets`() {
        val redaction = SecretRedaction(mapOf("FIRST" to "abc", "SECOND" to "cde"))

        val text = redaction.redact("typed abcde")

        assertEquals("typed \${FIRST}\${SECOND}", text)
    }

    @Test
    fun `replaces a secret's text and json escaped forms`() {
        val redaction = SecretRedaction(mapOf("PASSWORD" to "pa\"ss\\word"))
        val escapedForms = listOf("pa\\\"ss\\\\word", "pa\\\\\\\"ss\\\\\\\\word")

        val text = redaction.redact(escapedForms.joinToString(" "))

        assertEquals("\${PASSWORD} \${PASSWORD}", text)
    }

    @Test
    fun `replaces the escaped forms of a secret holding a tab and a line break`() {
        val redaction = SecretRedaction(mapOf("PASSWORD" to "pa\tss\nword"))

        val text = redaction.redact("typed \"pa\\tss\\nword\"")

        assertEquals("typed \"\${PASSWORD}\"", text)
    }

    @Test
    fun `ignores an empty secret`() {
        val redaction = SecretRedaction(mapOf("EMPTY" to ""))

        val text = redaction.redact("nothing to hide")

        assertEquals("nothing to hide", text)
    }
}
