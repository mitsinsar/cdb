package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

internal const val KIND_QUIT_REQUESTED = "quitRequested"

private const val CLOSED_WINDOWS_FIELD = "closedWindows"

internal fun CommandResult.QuitRequested.toQuitJson(): JsonObject =
    jsonObject(KIND_FIELD to KIND_QUIT_REQUESTED.toJson(), CLOSED_WINDOWS_FIELD to closedWindows.toJson())

internal fun FieldReader.readQuitRequested(): CommandResult.QuitRequested =
    CommandResult.QuitRequested(int(CLOSED_WINDOWS_FIELD))
