package com.mitsinsar.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JavaSpecificationVersionTest {
    @Test
    fun `reads the old and new version styles`() {
        assertEquals(8, javaVersionOf("1.8"))
        assertEquals(11, javaVersionOf("11"))
        assertEquals(21, javaVersionOf("21"))
    }

    @Test
    fun `reads nothing from junk`() {
        assertNull(javaVersionOf(null))
        assertNull(javaVersionOf(""))
        assertNull(javaVersionOf("eleven"))
        assertNull(javaVersionOf("1."))
    }
}
