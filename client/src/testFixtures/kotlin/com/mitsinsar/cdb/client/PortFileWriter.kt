package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.PortFileCodec
import com.mitsinsar.cdb.protocol.discovery.PortFileLocation
import java.nio.file.Files
import java.nio.file.Path

fun portFilePath(
    cdbHome: Path,
    portFile: PortFile,
): Path = PortFileLocation.pathFor(cdbHome, portFile.pid)

fun writePortFile(
    cdbHome: Path,
    portFile: PortFile,
) {
    Files.createDirectories(PortFileLocation.appsDirectory(cdbHome))
    Files.writeString(portFilePath(cdbHome, portFile), PortFileCodec.encode(portFile))
}
