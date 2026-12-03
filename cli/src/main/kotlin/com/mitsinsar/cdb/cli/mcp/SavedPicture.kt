package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.screenshot.PngSave
import com.mitsinsar.cdb.cli.screenshot.savePng
import com.mitsinsar.cdb.cli.text.LINE_BREAK
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import java.nio.file.Path

internal data class PictureText(
    val lines: List<String>,
    val warnings: List<String>,
)

internal class McpPicture(
    val text: PictureText,
    val json: JsonObject,
    val png: ByteArray,
)

internal sealed interface PictureSave {
    data object NotAsked : PictureSave

    data class Saved(
        val path: Path,
    ) : PictureSave

    data class Failed(
        val answer: ToolAnswer,
    ) : PictureSave
}

internal fun savePicture(
    png: ByteArray,
    output: Path?,
): PictureSave {
    if (output == null) return PictureSave.NotAsked
    return when (val saved = savePng(png, output)) {
        is PngSave.Saved -> PictureSave.Saved(saved.path)
        is PngSave.Failed -> PictureSave.Failed(failedWith(saved.failure))
    }
}

internal fun pictureAnswer(
    picture: McpPicture,
    output: Path?,
): ToolAnswer = savedPictureAnswer(picture, savePicture(picture.png, output))

internal fun savedPictureAnswer(
    picture: McpPicture,
    saved: PictureSave,
): ToolAnswer =
    when (saved) {
        is PictureSave.Failed -> saved.answer
        is PictureSave.Saved -> shownPictureAnswer(withPath(picture, saved.path))
        PictureSave.NotAsked -> shownPictureAnswer(picture)
    }

private fun shownPictureAnswer(shown: McpPicture): ToolAnswer {
    val text = withWarnings(shown.text.lines.joinToString(LINE_BREAK), shown.text.warnings)
    return ToolAnswer.Succeeded(text, shown.json, images = listOf(base64Of(shown.png)))
}

internal fun withSavedNote(
    line: String,
    path: Path?,
): String = path?.let { saved -> "$line ${McpToolText.savedTo(saved)}" } ?: line

private fun withPath(
    picture: McpPicture,
    path: Path,
): McpPicture {
    val lines = picture.text.lines
    val text = picture.text.copy(lines = listOf(withSavedNote(lines.first(), path)) + lines.drop(1))
    val json = JsonObject(mapOf("path" to JsonString(path.toString())) + picture.json.fields)
    return McpPicture(text, json, picture.png)
}
