package dev.cdb.protocol.response

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.boolean
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.children
import dev.cdb.protocol.codec.decodeObject
import dev.cdb.protocol.codec.double
import dev.cdb.protocol.codec.enumChoiceOr
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalBoolean
import dev.cdb.protocol.codec.optionalChild
import dev.cdb.protocol.codec.optionalStringList
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.tree.readUiNode
import dev.cdb.protocol.tree.readWindowTree
import dev.cdb.protocol.tree.toJsonObject

private const val KIND_INFO = "info"
private const val KIND_TREE = "tree"
private const val KIND_TAPPED = "tapped"
private const val KIND_SCREENSHOT = "screenshot"
private const val KIND_WAITED = "waited"
private const val KIND_TYPED = "typed"
private const val KIND_PRESSED = "pressed"

object CommandResultCodec {
    fun encode(result: CommandResult): String = result.toJsonObject().toJsonText()

    fun encodeObject(result: CommandResult): JsonObject = result.toJsonObject()

    fun decode(text: String): DecodeResult<CommandResult> = decodeObject(text) { reader -> reader.readCommandResult() }
}

internal fun CommandResult.toJsonObject(): JsonObject =
    when (this) {
        is CommandResult.InfoResult -> {
            toInfoJson()
        }

        is CommandResult.TreeResult -> {
            toTreeJson()
        }

        is CommandResult.Tapped -> {
            jsonObject(KIND_FIELD to KIND_TAPPED.toJson(), "node" to node?.toJsonObject())
        }

        is CommandResult.Typed -> {
            jsonObject(
                KIND_FIELD to KIND_TYPED.toJson(),
                "node" to node?.toJsonObject(),
                "characterCount" to characterCount.toJson(),
            )
        }

        is CommandResult.Pressed -> {
            jsonObject(KIND_FIELD to KIND_PRESSED.toJson(), "node" to node?.toJsonObject())
        }

        is CommandResult.Matches -> {
            toFoundJson()
        }

        is CommandResult.Asserted -> {
            toAssertedJson()
        }

        is HostResult -> {
            toHostJson()
        }

        is GestureResult -> {
            toGestureJson()
        }

        is CommandResult.Waited -> {
            jsonObject(KIND_FIELD to KIND_WAITED.toJson(), "outcome" to outcome.toJsonObject())
        }

        is CommandResult.ScreenshotResult -> {
            toScreenshotJson()
        }
    }

internal fun FieldReader.readCommandResult(): CommandResult =
    when (val kind = string(KIND_FIELD)) {
        KIND_INFO -> readInfoResult()
        KIND_WAITED -> CommandResult.Waited(child("outcome").readWaitOutcome())
        KIND_TREE -> readTreeResult()
        KIND_TAPPED -> CommandResult.Tapped(optionalChild("node")?.readUiNode())
        KIND_TYPED -> CommandResult.Typed(optionalChild("node")?.readUiNode(), int("characterCount"))
        KIND_PRESSED -> CommandResult.Pressed(optionalChild("node")?.readUiNode())
        KIND_FOUND_RESULT -> readMatches()
        KIND_ASSERTED_RESULT -> readAsserted()
        KIND_SCREENSHOT -> readScreenshotResult()
        else -> readHostResult(kind) ?: readGestureResult(kind) ?: unknownResult(kind)
    }

private fun FieldReader.unknownResult(kind: String): CommandResult =
    CommandResult.Tapped(null).also { reject(KIND_FIELD, "has unknown result kind \"$kind\"") }

private fun CommandResult.InfoResult.toInfoJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_INFO.toJson(),
        "agentVersion" to agentVersion.toJson(),
        "windowCount" to windowCount.toJson(),
        "commands" to commands.map { command -> command.toJson() }.toJsonArray(),
        "isUiStarted" to isUiStarted.toJson(),
        "features" to features.map { feature -> feature.toJson() }.toJsonArray(),
    )

private fun CommandResult.TreeResult.toTreeJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_TREE.toJson(),
        "windows" to windows.map { window -> window.toJsonObject() }.toJsonArray(),
        "hasTestTags" to hasTestTags.toJson(),
        "isComplete" to isComplete.toJson(),
    )

private fun CommandResult.ScreenshotResult.toScreenshotJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_SCREENSHOT.toJson(),
        "pngBase64" to pngBase64.toJson(),
        "width" to width.toJson(),
        "height" to height.toJson(),
        "scale" to scale.toJson(),
        "method" to method.wireName().toJson(),
        "tree" to tree?.toJsonObject(),
        "isTreeComplete" to incompleteTreeJson(),
    )

private fun CommandResult.ScreenshotResult.incompleteTreeJson(): JsonValue? =
    if (isTreeComplete) null else isTreeComplete.toJson()

private fun FieldReader.readScreenshotResult(): CommandResult.ScreenshotResult =
    CommandResult.ScreenshotResult(
        pngBase64 = string("pngBase64"),
        width = int("width"),
        height = int("height"),
        scale = double("scale"),
        method = enumChoiceOr("method", CaptureMethod.UNKNOWN),
        tree = optionalChild("tree")?.readWindowTree(),
        isTreeComplete = optionalBoolean("isTreeComplete") ?: true,
    )

private fun FieldReader.readTreeResult(): CommandResult.TreeResult =
    CommandResult.TreeResult(
        windows = children("windows").map { reader -> reader.readWindowTree() },
        hasTestTags = boolean("hasTestTags"),
        isComplete = optionalBoolean("isComplete") ?: true,
    )

private fun FieldReader.readInfoResult(): CommandResult.InfoResult =
    CommandResult.InfoResult(
        agentVersion = string("agentVersion"),
        windowCount = int("windowCount"),
        commands = optionalStringList("commands") ?: SLICE_ONE_COMMANDS,
        isUiStarted = optionalBoolean("isUiStarted") ?: true,
        features = optionalStringList("features") ?: emptyList(),
    )
