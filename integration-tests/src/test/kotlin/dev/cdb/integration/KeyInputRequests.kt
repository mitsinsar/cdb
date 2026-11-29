package dev.cdb.integration

import dev.cdb.cli.client.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.KeyName
import dev.cdb.protocol.request.KeyPress
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import java.nio.file.Path

const val SEARCH_FIELD_NAME = "Search"
private const val ELEMENT_OUTSIDE_SEARCH_FIELD = "Increment"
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

// Right after an element takes focus, Compose can briefly list only that element in the tree.
fun awaitTreeAfterFocusChange(
    app: SampleAppProcess,
    elementOutsideFocus: String = ELEMENT_OUTSIDE_SEARCH_FIELD,
) {
    awaitNamedNode(app, elementOutsideFocus)
}
