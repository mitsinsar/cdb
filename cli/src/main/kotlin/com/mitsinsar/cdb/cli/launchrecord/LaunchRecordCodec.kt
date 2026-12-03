package com.mitsinsar.cdb.cli.launchrecord

import com.mitsinsar.cdb.cli.json.JsonFieldReader
import com.mitsinsar.cdb.cli.json.optionalBoolean
import com.mitsinsar.cdb.cli.json.optionalString
import com.mitsinsar.cdb.cli.json.optionalStringList
import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.output.jsonTextOrNull
import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.json.parseJson
import com.mitsinsar.cdb.protocol.json.toJsonText

private const val RECORD_VERSION = 1L
private const val LOCALE_FIELD = "locale"
private const val TIME_ZONE_FIELD = "timeZone"
private const val SCALE_FIELD = "scale"
private const val GRADLE_FIELD = "gradle"
private const val TASK_FIELD = "task"
private const val GRADLE_ARGS_FIELD = "gradleArgs"
private const val BUNDLE_FIELD = "bundle"
private const val OWN_RUNTIME_FIELD = "ownRuntime"
private const val COPY_FIELD = "copy"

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
        gradle = optionalBoolean(GRADLE_FIELD),
        task = optionalString(TASK_FIELD),
        gradleArgs = optionalStringList(GRADLE_ARGS_FIELD),
        bundle = optionalString(BUNDLE_FIELD),
        ownRuntime = optionalBoolean(OWN_RUNTIME_FIELD),
        copy = optionalBoolean(COPY_FIELD),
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
            "logFile" to jsonTextOrNull(logFile),
        ).fields + launch.toFields(),
    )

private fun RecordedArguments.toFields(): Map<String, JsonValue> =
    mapOf(
        "jar" to jsonTextOrNull(jar),
        "classpath" to jsonTextOrNull(classpath),
        "main" to jsonTextOrNull(main),
        "args" to args.toJsonValue(),
        "java" to jsonTextOrNull(java),
        "command" to command.toJsonValue(),
        "jvmArgs" to jvmArgs.toJsonValue(),
        "envKeys" to envKeys.toJsonValue(),
        "unsetEnv" to unsetEnv.toJsonValue(),
        "cwd" to jsonTextOrNull(cwd),
        "givenName" to jsonTextOrNull(givenName),
        "dataDir" to jsonTextOrNull(dataDir),
        "agent" to jsonTextOrNull(agent),
        "inject" to jsonTextOrNull(inject),
        "until" to JsonString(until),
        "log" to jsonTextOrNull(log),
        LOCALE_FIELD to jsonTextOrNull(locale),
        TIME_ZONE_FIELD to jsonTextOrNull(timeZone),
        SCALE_FIELD to jsonTextOrNull(scale),
        GRADLE_FIELD to JsonBoolean(gradle),
        TASK_FIELD to jsonTextOrNull(task),
        GRADLE_ARGS_FIELD to gradleArgs.toJsonValue(),
        BUNDLE_FIELD to jsonTextOrNull(bundle),
        OWN_RUNTIME_FIELD to JsonBoolean(ownRuntime),
        COPY_FIELD to JsonBoolean(copy),
    )

private fun List<String>.toJsonValue(): JsonValue = JsonArray(map { text -> JsonString(text) })
