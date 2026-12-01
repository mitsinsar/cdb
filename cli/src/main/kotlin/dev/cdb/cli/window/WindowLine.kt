package dev.cdb.cli.window

import dev.cdb.cli.dump.windowLabel
import dev.cdb.cli.labelOf
import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.cli.text.alignedLines
import dev.cdb.cli.text.boundsText
import dev.cdb.cli.text.numberText
import dev.cdb.cli.text.quoted
import dev.cdb.protocol.codec.wireName
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.WindowState

private const val DETAIL_SEPARATOR = "  "

internal fun windowLines(windows: List<WindowInfo>): List<String> = alignedLines(windows.map(::windowRow))

internal fun windowChoiceLines(windows: List<WindowInfo>): List<String> =
    alignedLines(windows.map { info -> listOf(info.index.toString(), info.kind.wireName(), quoted(info.title)) })

internal fun windowName(info: WindowInfo): String {
    if (info.title.isEmpty()) return windowLabel(info.index)
    return "${windowLabel(info.index)} ${quoted(info.title)}"
}

internal fun windowSubject(
    info: WindowInfo,
    app: PortFile,
): String = "${windowName(info)} of ${labelOf(app)}"

internal fun windowJson(info: WindowInfo): JsonObject =
    jsonObjectOf(
        "index" to jsonNumber(info.index.toLong()),
        "title" to JsonString(info.title),
        "kind" to JsonString(info.kind.wireName()),
        "bounds" to boundsJson(info.bounds),
        "scale" to JsonNumber(info.scale),
        "states" to JsonArray(orderedStates(info.states).map { state -> JsonString(state.wireName()) }),
        "owner" to ownerJson(info.ownerIndex),
    )

private fun windowRow(info: WindowInfo): List<String> =
    listOf(info.index.toString(), info.kind.wireName(), quoted(info.title), boundsText(info.bounds), detailsOf(info))

private fun detailsOf(info: WindowInfo): String =
    listOfNotNull(
        "scale ${numberText(info.scale)}",
        orderedStates(info.states).joinToString(" ") { state -> state.wireName() }.ifEmpty { null },
        info.ownerIndex?.let { owner -> "owner $owner" },
    ).joinToString(DETAIL_SEPARATOR)

private fun orderedStates(states: List<WindowState>): List<WindowState> = states.sorted()

private fun boundsJson(bounds: Bounds): JsonObject =
    jsonObjectOf(
        "x" to JsonNumber(bounds.x),
        "y" to JsonNumber(bounds.y),
        "width" to JsonNumber(bounds.width),
        "height" to JsonNumber(bounds.height),
    )

private fun ownerJson(ownerIndex: Int?): JsonValue {
    if (ownerIndex == null) return JsonNull
    return jsonNumber(ownerIndex.toLong())
}
