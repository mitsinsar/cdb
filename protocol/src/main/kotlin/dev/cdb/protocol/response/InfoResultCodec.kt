package dev.cdb.protocol.response

import dev.cdb.protocol.codec.FieldReader
import dev.cdb.protocol.codec.KIND_FIELD
import dev.cdb.protocol.codec.int
import dev.cdb.protocol.codec.jsonObject
import dev.cdb.protocol.codec.optionalBoolean
import dev.cdb.protocol.codec.optionalStringList
import dev.cdb.protocol.codec.string
import dev.cdb.protocol.codec.toJson
import dev.cdb.protocol.codec.toJsonArray
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS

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
