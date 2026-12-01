package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.long
import dev.cdb.protocol.codec.optionalBoolean
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

internal const val COMMAND_FIELD = "command"
private const val CONDITION_FIELD = "condition"
private const val WITH_TREE_FIELD = "withTree"

internal fun Command.toJsonObject(): JsonObject =
    when (this) {
        Command.Info -> {
            jsonObject(COMMAND_FIELD to wireName.toJson())
        }

        is Command.Dump -> {
            jsonObject(COMMAND_FIELD to wireName.toJson(), WINDOW_FIELD to window?.toJsonObject())
        }

        is Command.Tap -> {
            toTapJson()
        }

        is Command.Screenshot -> {
            toScreenshotJson()
        }

        is Command.Wait -> {
            toWaitJson()
        }

        is Command.Type -> {
            toTypeJson()
        }

        is Command.Key -> {
            toKeyJson()
        }

        is Command.Find -> {
            toFindJson()
        }

        is Command.Assert -> {
            toAssertJson()
        }

        is HostCommand -> {
            toHostJson()
        }

        is GestureCommand -> {
            toGestureJson()
        }

        is WindowCommand -> {
            toWindowJson()
        }
    }

internal fun FieldReader.readCommand(): Command =
    when (val name = string(COMMAND_FIELD)) {
        COMMAND_INFO -> {
            Command.Info
        }

        COMMAND_DUMP -> {
            Command.Dump(readOptionalWindow())
        }

        COMMAND_TAP -> {
            Command.Tap(child(TARGET_FIELD).readTapTarget(), readOptionalWindow())
        }

        COMMAND_SCREENSHOT -> {
            readScreenshot()
        }

        COMMAND_WAIT -> {
            readWait()
        }

        COMMAND_TYPE -> {
            readType()
        }

        COMMAND_KEY -> {
            readKey()
        }

        COMMAND_FIND -> {
            readFind()
        }

        COMMAND_ASSERT -> {
            readAssert()
        }

        else -> {
            readGroupedCommand(name)
        }
    }

private fun FieldReader.readGroupedCommand(name: String): Command =
    readGesture(name) ?: readHostCommand(name) ?: readWindowCommand(name)
        ?: Command.Info.also { reject(COMMAND_FIELD, "has unknown command \"$name\"") }

private fun Command.Tap.toTapJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
    )

private fun Command.Wait.toWaitJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        CONDITION_FIELD to condition.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
        "timeoutMs" to timeoutMs.toJson(),
        "pollMs" to pollMs.toJson(),
        "quietForMs" to quietForMs.toJson(),
    )

private fun FieldReader.readWait(): Command.Wait =
    Command.Wait(
        condition = child(CONDITION_FIELD).readWaitCondition(),
        window = readOptionalWindow(),
        timeoutMs = long("timeoutMs"),
        pollMs = long("pollMs"),
        quietForMs = long("quietForMs"),
    )

private fun Command.Screenshot.toScreenshotJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        WINDOW_FIELD to window?.toJsonObject(),
        WITH_TREE_FIELD to withTreeJson(),
    )

private fun Command.Screenshot.withTreeJson(): JsonValue? = if (withTree) withTree.toJson() else null

private fun FieldReader.readScreenshot(): Command.Screenshot =
    Command.Screenshot(readOptionalWindow(), optionalBoolean(WITH_TREE_FIELD) ?: false)
