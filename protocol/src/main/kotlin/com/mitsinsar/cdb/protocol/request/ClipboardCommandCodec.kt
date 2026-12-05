package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.boolean
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

private const val TEXT_FIELD = "text"
private const val RESTORE_FIELD = "restore"

internal fun ClipboardCommand.toClipboardJson(): JsonObject =
    when (this) {
        Command.ClipboardGet -> jsonObject(COMMAND_FIELD to wireName.toJson())
        is Command.ClipboardSet -> toClipboardSetJson()
        is Command.Paste -> toPasteJson()
    }

internal fun FieldReader.readClipboard(name: String): ClipboardCommand? =
    when (name) {
        COMMAND_CLIPBOARD_GET -> Command.ClipboardGet
        COMMAND_CLIPBOARD_SET -> readClipboardSet()
        COMMAND_PASTE -> readPaste()
        else -> null
    }

private fun Command.ClipboardSet.toClipboardSetJson(): JsonObject =
    jsonObject(COMMAND_FIELD to wireName.toJson(), TEXT_FIELD to text.toJson())

private fun Command.Paste.toPasteJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TEXT_FIELD to text.toJson(),
        TARGET_FIELD to target?.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        RESTORE_FIELD to restore.toJson(),
        TARGET_WAIT_FIELD to targetWaitMs.toTargetWaitJson(),
        SCROLL_INTO_VIEW_FIELD to scrollIntoView.toScrollIntoViewJson(),
    )

private fun FieldReader.readClipboardSet(): Command.ClipboardSet = Command.ClipboardSet(string(TEXT_FIELD))

private fun FieldReader.readPaste(): Command.Paste =
    Command.Paste(
        text = string(TEXT_FIELD),
        target = readOptionalElementTarget(),
        window = readOptionalWindow(),
        restore = boolean(RESTORE_FIELD),
        targetWaitMs = readTargetWaitMs(),
        scrollIntoView = readScrollIntoView(),
    )
