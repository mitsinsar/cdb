package dev.cdb.cli.launchrecord

import dev.cdb.cli.json.JsonFieldReader
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.parseJson
import dev.cdb.protocol.json.toJsonText

private const val RECORD_VERSION = 1L
private const val LOCALE_FIELD = "locale"
private const val TIME_ZONE_FIELD = "timeZone"
private const val SCALE_FIELD = "scale"

internal object LaunchRecordCodec {
    fun encode(record: LaunchRecord): String = record.toJsonObject().toJsonText()

    fun decode(text: String): DecodeResult<LaunchRecord> =
        when (val parsed = parseJson(text)) {
            is JsonParseResult.Invalid -> DecodeResult.Rejected("it is not valid JSON (${parsed.reason})")
            is JsonParseResult.Parsed -> decodeValue(parsed.value)
        }
}

private fun decodeValue(value: JsonValue): DecodeResult<LaunchRecord> {
    if (value !is JsonObject) return DecodeResult.Rejected("it is not a JSON object")
    val reader = JsonFieldReader(value)
    val version = reader.long("version")
    reader.problem?.let { problem -> return DecodeResult.Rejected(problem) }
    if (version != RECORD_VERSION) {
        return DecodeResult.Rejected("its version is $version, and this cdb reads version $RECORD_VERSION")
    }
    val record = reader.readRecord()
    reader.problem?.let { problem -> return DecodeResult.Rejected(problem) }
    return withCheckedLaunchId(record)
}

private fun withCheckedLaunchId(record: LaunchRecord): DecodeResult<LaunchRecord> {
    if (!isLaunchId(record.launchId)) {
        return DecodeResult.Rejected("its launchId \"${record.launchId}\" is not a launch id")
    }
    return DecodeResult.Decoded(record)
}

private fun JsonFieldReader.readRecord(): LaunchRecord =
    LaunchRecord(
        launchId = string("launchId"),
        name = string("name"),
        pid = long("pid"),
        startedAt = string("startedAt"),
        workingDirectory = string("workingDirectory"),
        logFile = nullableString("logFile"),
        launch = readArguments(),
    )

private fun JsonFieldReader.readArguments(): RecordedArguments =
    RecordedArguments(
        jar = nullableString("jar"),
        classpath = nullableString("classpath"),
        main = nullableString("main"),
        args = stringList("args"),
        java = nullableString("java"),
        command = stringList("command"),
        jvmArgs = stringList("jvmArgs"),
        envKeys = stringList("envKeys"),
        unsetEnv = stringList("unsetEnv"),
        cwd = nullableString("cwd"),
        givenName = nullableString("givenName"),
        dataDir = nullableString("dataDir"),
        agent = nullableString("agent"),
        inject = nullableString("inject"),
        until = string("until"),
        log = nullableString("log"),
        locale = optionalString(LOCALE_FIELD),
        timeZone = optionalString(TIME_ZONE_FIELD),
        scale = optionalString(SCALE_FIELD),
    )

private fun LaunchRecord.toJsonObject(): JsonObject =
    JsonObject(
        jsonObjectOf(
            "version" to jsonNumber(RECORD_VERSION),
            "launchId" to JsonString(launchId),
            "name" to JsonString(name),
            "pid" to jsonNumber(pid),
            "startedAt" to JsonString(startedAt),
            "workingDirectory" to JsonString(workingDirectory),
            "logFile" to logFile.toJsonValue(),
        ).fields + launch.toFields(),
    )

private fun RecordedArguments.toFields(): Map<String, JsonValue> =
    mapOf(
        "jar" to jar.toJsonValue(),
        "classpath" to classpath.toJsonValue(),
        "main" to main.toJsonValue(),
        "args" to args.toJsonValue(),
        "java" to java.toJsonValue(),
        "command" to command.toJsonValue(),
        "jvmArgs" to jvmArgs.toJsonValue(),
        "envKeys" to envKeys.toJsonValue(),
        "unsetEnv" to unsetEnv.toJsonValue(),
        "cwd" to cwd.toJsonValue(),
        "givenName" to givenName.toJsonValue(),
        "dataDir" to dataDir.toJsonValue(),
        "agent" to agent.toJsonValue(),
        "inject" to inject.toJsonValue(),
        "until" to JsonString(until),
        "log" to log.toJsonValue(),
        LOCALE_FIELD to locale.toJsonValue(),
        TIME_ZONE_FIELD to timeZone.toJsonValue(),
        SCALE_FIELD to scale.toJsonValue(),
    )

private fun String?.toJsonValue(): JsonValue = if (this == null) JsonNull else JsonString(this)

private fun List<String>.toJsonValue(): JsonValue = JsonArray(map { text -> JsonString(text) })
