package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.codec.CHECK_FIELD
import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.json.JsonObject

internal fun Command.Find.toFindJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
    )

internal fun Command.Assert.toAssertJson(): JsonObject =
    jsonObject(
        COMMAND_FIELD to wireName.toJson(),
        TARGET_FIELD to target.toJsonObject(),
        CHECK_FIELD to check.toJsonObject(),
        WINDOW_FIELD to window?.toJsonObject(),
    )

internal fun FieldReader.readFind(): Command.Find = Command.Find(readElementTarget(), readOptionalWindow())

internal fun FieldReader.readAssert(): Command.Assert =
    Command.Assert(readElementTarget(), readCheck(CHECK_FIELD), readOptionalWindow())
