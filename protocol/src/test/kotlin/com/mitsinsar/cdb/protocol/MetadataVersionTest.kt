package com.mitsinsar.cdb.protocol

import com.mitsinsar.cdb.protocol.request.Command
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val KOTLIN_FLOOR = KotlinVersion(2, 0, 0)

class MetadataVersionTest {
    @Test
    fun `writes metadata no newer than kotlin two point zero`() {
        val metadataVersion = Command::class.java.getAnnotation(Metadata::class.java).metadataVersion

        val written = KotlinVersion(metadataVersion[0], metadataVersion[1], metadataVersion[2])

        assertTrue(written <= KOTLIN_FLOOR, "Metadata version: $written")
    }
}
