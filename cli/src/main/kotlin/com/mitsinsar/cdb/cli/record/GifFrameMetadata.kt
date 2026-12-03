package com.mitsinsar.cdb.cli.record

import java.awt.image.BufferedImage
import javax.imageio.ImageTypeSpecifier
import javax.imageio.ImageWriter
import javax.imageio.metadata.IIOMetadata
import javax.imageio.metadata.IIOMetadataNode

private const val GRAPHIC_CONTROL = "GraphicControlExtension"
private const val APPLICATION_EXTENSIONS = "ApplicationExtensions"
private const val APPLICATION_EXTENSION = "ApplicationExtension"
private const val LOOP_APPLICATION = "NETSCAPE"
private const val LOOP_AUTHENTICATION = "2.0"
private const val LOOP_SUB_BLOCK = 1.toByte()
private const val FALSE = "FALSE"

internal data class GifFrameTiming(
    val delayCs: Int,
    val isFirst: Boolean,
)

internal fun gifFrameMetadata(
    writer: ImageWriter,
    image: BufferedImage,
    timing: GifFrameTiming,
): IIOMetadata {
    val metadata = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(image), null)
    val format = metadata.nativeMetadataFormatName
    val root = metadata.getAsTree(format) as IIOMetadataNode
    setDelay(childOf(root, GRAPHIC_CONTROL), timing.delayCs)
    if (timing.isFirst) addLoopForever(childOf(root, APPLICATION_EXTENSIONS))
    metadata.setFromTree(format, root)
    return metadata
}

private fun setDelay(
    control: IIOMetadataNode,
    delayCs: Int,
) {
    control.setAttribute("disposalMethod", "none")
    control.setAttribute("userInputFlag", FALSE)
    control.setAttribute("transparentColorFlag", FALSE)
    control.setAttribute("delayTime", delayCs.toString())
    control.setAttribute("transparentColorIndex", "0")
}

// The NETSCAPE 2.0 sub-block is 1 followed by the loop count as a little-endian short; a count of 0 loops forever.
private fun addLoopForever(extensions: IIOMetadataNode) {
    val loop = IIOMetadataNode(APPLICATION_EXTENSION)
    loop.setAttribute("applicationID", LOOP_APPLICATION)
    loop.setAttribute("authenticationCode", LOOP_AUTHENTICATION)
    loop.userObject = byteArrayOf(LOOP_SUB_BLOCK, 0, 0)
    extensions.appendChild(loop)
}

private fun childOf(
    root: IIOMetadataNode,
    name: String,
): IIOMetadataNode {
    val existing = (0 until root.length).map(root::item).firstOrNull { node -> node.nodeName == name }
    return existing as? IIOMetadataNode ?: IIOMetadataNode(name).also(root::appendChild)
}
