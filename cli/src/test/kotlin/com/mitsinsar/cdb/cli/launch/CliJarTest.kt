package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files

class CliJarTest {
    @Test
    fun `finds where the cli code is loaded from`() {
        val location = ownCliJar()

        assertNotNull(location)
        assertTrue(Files.exists(location))
    }
}
