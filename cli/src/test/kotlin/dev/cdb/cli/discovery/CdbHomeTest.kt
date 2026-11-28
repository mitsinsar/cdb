package dev.cdb.cli.discovery

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class CdbHomeTest {
    @Test
    fun `uses the CDB_HOME override when it is set`() {
        val home = CdbHome.resolve(environment = mapOf("CDB_HOME" to "/data/cdb"), userHome = "/users/ada")

        assertEquals(Path.of("/data/cdb"), home)
    }

    @Test
    fun `falls back to the default when the override is empty`() {
        val home = CdbHome.resolve(environment = mapOf("CDB_HOME" to ""), userHome = "/users/ada")

        assertEquals(Path.of("/users/ada/.cdb"), home)
    }

    @Test
    fun `uses the cdb folder in the user home when there is no override`() {
        val home = CdbHome.resolve(environment = emptyMap(), userHome = "/users/ada")

        assertEquals(Path.of("/users/ada/.cdb"), home)
    }
}
