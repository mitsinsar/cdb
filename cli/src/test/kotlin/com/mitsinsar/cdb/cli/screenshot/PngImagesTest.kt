package com.mitsinsar.cdb.cli.screenshot

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PngImagesTest {
    @Test
    fun `reads nothing when the decoder throws an unchecked exception`() {
        val image = decodedOrNull { throw ArrayIndexOutOfBoundsException("Index 4096 out of bounds for length 4096") }

        assertEquals(null, image)
    }

    @Test
    fun `reads nothing when the bytes are not an image`() {
        val image = readPng("not a png".toByteArray())

        assertEquals(null, image)
    }
}
