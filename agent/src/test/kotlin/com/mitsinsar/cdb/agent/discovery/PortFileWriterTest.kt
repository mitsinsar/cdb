package com.mitsinsar.cdb.agent.discovery

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

class PortFileWriterTest {
    private val portFile =
        PortFile(
            pid = 4242L,
            port = 51234,
            token = "secret",
            name = "SampleApp",
            agentVersion = "0.1.0",
            protocolVersion = 1,
            startedAt = "2026-11-29T10:00:00Z",
        )

    @Test
    fun `writes the port file under apps named by its pid`(
        @TempDir cdbHome: Path,
    ) {
        PortFileWriter(cdbHome).write(portFile)

        val path = cdbHome.resolve("apps").resolve("4242.json")
        assertEquals(DecodeResult.Decoded(portFile), PortFileCodec.decode(Files.readString(path)))
    }

    @Test
    fun `writes the port file readable only by its owner`(
        @TempDir cdbHome: Path,
    ) {
        val writer = PortFileWriter(cdbHome)
        writer.write(portFile)

        val path = writer.pathFor(portFile.pid)
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(path)))
    }

    @Test
    fun `leaves no temporary file behind`(
        @TempDir cdbHome: Path,
    ) {
        PortFileWriter(cdbHome).write(portFile)

        val appsDirectory = cdbHome.resolve("apps")
        val fileNames =
            appsDirectory
                .toFile()
                .list()
                .orEmpty()
                .toList()
        assertEquals(listOf("4242.json"), fileNames)
    }
}
