package com.mitsinsar.cdb.protocol.discovery

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class PortFileLocationTest {
    @Test
    fun `puts the default home in the cdb folder of the user home`() {
        assertEquals(Path.of("/users/ada/.cdb"), PortFileLocation.defaultHome("/users/ada"))
    }

    @Test
    fun `names the port file after the pid in the apps folder`() {
        val path = PortFileLocation.pathFor(Path.of("/data/cdb"), pid = 4242L)

        assertEquals(Path.of("/data/cdb/apps/4242.json"), path)
    }

    @Test
    fun `recognises a port file by its extension`() {
        assertTrue(PortFileLocation.isPortFile(Path.of("/data/cdb/apps/4242.json")))
        assertFalse(PortFileLocation.isPortFile(Path.of("/data/cdb/apps/4242-1.tmp")))
    }
}
