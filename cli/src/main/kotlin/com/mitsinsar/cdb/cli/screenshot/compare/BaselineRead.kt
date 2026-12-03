package com.mitsinsar.cdb.cli.screenshot.compare

import com.mitsinsar.cdb.cli.screenshot.PixelImage
import com.mitsinsar.cdb.cli.screenshot.pixelImageOf
import com.mitsinsar.cdb.cli.screenshot.readPng
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

internal sealed interface BaselineRead {
    data class Read(
        val image: PixelImage,
    ) : BaselineRead

    sealed interface Refused : BaselineRead

    data object Missing : Refused

    data class Unreadable(
        val reason: String,
    ) : Refused
}

internal fun readBaseline(path: Path): BaselineRead {
    if (!Files.exists(path)) return BaselineRead.Missing
    val bytes =
        try {
            Files.readAllBytes(path)
        } catch (error: IOException) {
            return BaselineRead.Unreadable(error.message ?: error.javaClass.simpleName)
        }
    val image = readPng(bytes) ?: return BaselineRead.Unreadable(CompareRefusalText.NOT_AN_IMAGE)
    return BaselineRead.Read(pixelImageOf(image))
}
