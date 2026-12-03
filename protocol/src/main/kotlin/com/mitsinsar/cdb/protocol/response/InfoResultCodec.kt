package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.codec.FieldReader
import com.mitsinsar.cdb.protocol.codec.KIND_FIELD
import com.mitsinsar.cdb.protocol.codec.int
import com.mitsinsar.cdb.protocol.codec.jsonObject
import com.mitsinsar.cdb.protocol.codec.optionalBoolean
import com.mitsinsar.cdb.protocol.codec.optionalStringList
import com.mitsinsar.cdb.protocol.codec.string
import com.mitsinsar.cdb.protocol.codec.toJson
import com.mitsinsar.cdb.protocol.codec.toJsonArray
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS

internal const val KIND_INFO = "info"

internal fun CommandResult.InfoResult.toInfoJson(): JsonObject =
    jsonObject(
        KIND_FIELD to KIND_INFO.toJson(),
        "agentVersion" to agentVersion.toJson(),
        "windowCount" to windowCount.toJson(),
        "commands" to commands.map { command -> command.toJson() }.toJsonArray(),
        "isUiStarted" to isUiStarted.toJson(),
        "features" to features.map { feature -> feature.toJson() }.toJsonArray(),
    )

internal fun FieldReader.readInfoResult(): CommandResult.InfoResult =
    CommandResult.InfoResult(
        agentVersion = string("agentVersion"),
        windowCount = int("windowCount"),
        commands = optionalStringList("commands") ?: SLICE_ONE_COMMANDS,
        isUiStarted = optionalBoolean("isUiStarted") ?: true,
        features = optionalStringList("features") ?: emptyList(),
    )
