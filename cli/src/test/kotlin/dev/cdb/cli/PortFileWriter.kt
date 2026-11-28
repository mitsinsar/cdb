package dev.cdb.cli

import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileCodec
import java.nio.file.Files
import java.nio.file.Path

internal fun portFilePath(
    cdbHome: Path,
    portFile: PortFile,
): Path = cdbHome.resolve("apps").resolve("${portFile.pid}.json")

internal fun writePortFile(
    cdbHome: Path,
    portFile: PortFile,
) {
    Files.createDirectories(cdbHome.resolve("apps"))
    Files.writeString(portFilePath(cdbHome, portFile), PortFileCodec.encode(portFile))
}
