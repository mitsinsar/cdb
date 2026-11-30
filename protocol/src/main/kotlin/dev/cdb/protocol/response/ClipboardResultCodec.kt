package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalChild
import dev.cdb.protocol.codec.optionalString
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.tree.readUiNode
import dev.cdb.protocol.tree.toJsonObject

private const val KIND_CLIPBOARD = "clipboard"
private const val KIND_CLIPBOARD_SET = "clipboardSet"
private const val KIND_PASTED = "pasted"

private const val TEXT_FIELD = "text"
private const val NODE_FIELD = "node"
private const val CHARACTER_COUNT_FIELD = "characterCount"

internal fun ClipboardResult.toClipboardJson(): JsonObject =
    when (this) {
        is CommandResult.ClipboardText -> toClipboardTextJson()
        CommandResult.ClipboardWritten -> clipboardWrittenJson()
        is CommandResult.Pasted -> toPastedJson()
    }

private fun CommandResult.ClipboardText.toClipboardTextJson(): JsonObject =
    jsonObject(KIND_FIELD to KIND_CLIPBOARD.toJson(), TEXT_FIELD to text?.toJson())

private fun clipboardWrittenJson(): JsonObject = jsonObject(KIND_FIELD to KIND_CLIPBOARD_SET.toJson())

private fun CommandResult.Pasted.toPastedJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_PASTED.toJson(),
        NODE_FIELD to node?.toJsonObject(),
        CHARACTER_COUNT_FIELD to characterCount.toJson(),
    )

internal fun FieldReader.readClipboardResult(kind: String): ClipboardResult? =
    when (kind) {
        KIND_CLIPBOARD -> CommandResult.ClipboardText(optionalString(TEXT_FIELD))
        KIND_CLIPBOARD_SET -> CommandResult.ClipboardWritten
        KIND_PASTED -> CommandResult.Pasted(optionalChild(NODE_FIELD)?.readUiNode(), int(CHARACTER_COUNT_FIELD))
        else -> null
    }
