@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response
import java.nio.file.Path

const val SEARCH_FIELD_NAME = "Search"
private const val FIELD_VALUE_TIMEOUT_MS = 5_000L

fun typeInto(
    text: String,
    target: TapTarget?,
): Command.Type = Command.Type(text, target, window = null)

fun pressKeys(
    target: TapTarget?,
    vararg keys: KeyName,
): Command.Key = Command.Key(keys.map { key -> KeyPress(key) }, target, window = null)

fun successOf(result: ClientResult): CommandResult? =
    ((result as? ClientResult.Answered)?.outcome as? Response.Outcome.Success)?.result

fun awaitFieldValue(
    app: SampleAppProcess,
    name: String,
    expected: String,
): String? {
    var lastValue: String? = null
    awaitCondition(FIELD_VALUE_TIMEOUT_MS) {
        lastValue = readNamedValue(app, name)
        lastValue == expected
    }
    return lastValue
}

fun <T> withSearchField(
    sample: SampleAppBuild,
    cdbHome: Path,
    use: (SampleAppProcess) -> T,
): T =
    SampleAppProcess.start(sample, cdbHome).use { app ->
        awaitNamedNode(app, SEARCH_FIELD_NAME)
        use(app)
    }
