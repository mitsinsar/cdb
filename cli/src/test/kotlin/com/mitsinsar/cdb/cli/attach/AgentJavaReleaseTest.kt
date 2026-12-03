package com.mitsinsar.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

private val CLASS_FILE_MAGIC = intArrayOf(0xCA, 0xFE, 0xBA, 0xBE)

private fun bytesOf(vararg values: Int): ByteArray = ByteArray(values.size) { index -> values[index].toByte() }

class AgentJavaReleaseTest {
    @Test
    fun `reads Java 11 from a class file header`() {
        val header = bytesOf(*CLASS_FILE_MAGIC, 0x00, 0x00, 0x00, 0x37)

        assertEquals(11, javaReleaseOfClassFile(header))
    }

    @Test
    fun `reads nothing from bytes that are not a class file`() {
        assertNull(javaReleaseOfClassFile(ByteArray(8)))
        assertNull(javaReleaseOfClassFile(bytesOf(*CLASS_FILE_MAGIC)))
    }
}
