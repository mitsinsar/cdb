package dev.cdb.protocol.request

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.child
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

private const val COMMAND_FIELD = "command"
private const val TARGET_FIELD = "target"
private const val COMMAND_INFO = "info"
private const val COMMAND_DUMP = "dump"
private const val COMMAND_TAP = "tap"
private const val COMMAND_SCREENSHOT = "screenshot"

internal fun Command.toJsonObject(): JsonObject =
    when (this) {
        Command.Info -> {
            jsonObject(COMMAND_FIELD to COMMAND_INFO.toJson())
        }

        is Command.Dump -> {
            jsonObject(COMMAND_FIELD to COMMAND_DUMP.toJson(), WINDOW_FIELD to window?.toJsonObject())
        }

        is Command.Tap -> {
            jsonObject(
                COMMAND_FIELD to COMMAND_TAP.toJson(),
                TARGET_FIELD to target.toJsonObject(),
                WINDOW_FIELD to window?.toJsonObject(),
            )
        }

        is Command.Screenshot -> {
            jsonObject(COMMAND_FIELD to COMMAND_SCREENSHOT.toJson(), WINDOW_FIELD to window?.toJsonObject())
        }
    }

internal fun FieldReader.readCommand(): Command =
    when (val name = string(COMMAND_FIELD)) {
        COMMAND_INFO -> Command.Info
        COMMAND_DUMP -> Command.Dump(readOptionalWindow())
        COMMAND_TAP -> Command.Tap(child(TARGET_FIELD).readTapTarget(), readOptionalWindow())
        COMMAND_SCREENSHOT -> Command.Screenshot(readOptionalWindow())
        else -> Command.Info.also { reject(COMMAND_FIELD, "has unknown command \"$name\"") }
    }
