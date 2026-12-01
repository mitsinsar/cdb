package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.json.JsonObject

internal const val KIND_QUIT_REQUESTED = "quitRequested"

private const val CLOSED_WINDOWS_FIELD = "closedWindows"

internal fun CommandResult.QuitRequested.toQuitJson(): JsonObject =
    jsonObject(KIND_FIELD to KIND_QUIT_REQUESTED.toJson(), CLOSED_WINDOWS_FIELD to closedWindows.toJson())

internal fun FieldReader.readQuitRequested(): CommandResult.QuitRequested =
    CommandResult.QuitRequested(int(CLOSED_WINDOWS_FIELD))
