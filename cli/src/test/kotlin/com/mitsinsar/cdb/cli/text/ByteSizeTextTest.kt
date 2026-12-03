package com.mitsinsar.cdb.cli.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ByteSizeTextTest {
    @Test
    fun `writes bytes below one kibibyte as bytes`() {
        val texts = listOf(0L, 512L, 1_023L).map(::byteSizeText)

        assertEquals(listOf("0 B", "512 B", "1023 B"), texts)
    }

    @Test
    fun `writes kibibytes with one decimal`() {
        val texts = listOf(1_024L, 1_536L).map(::byteSizeText)

        assertEquals(listOf("1.0 KiB", "1.5 KiB"), texts)
    }

    @Test
    fun `writes mebibytes and gibibytes`() {
        val texts = listOf(222_716_723L, 4_294_967_296L).map(::byteSizeText)

        assertEquals(listOf("212.4 MiB", "4.0 GiB"), texts)
    }
}
