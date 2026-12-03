package com.mitsinsar.cdb.cli.window

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonNumberOrNull
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.cli.text.boundsText
import com.mitsinsar.cdb.cli.text.numberText
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowState

private const val DETAIL_SEPARATOR = "  "

internal fun windowLines(windows: List<WindowInfo>): List<String> = alignedLines(windows.map(::windowRow))

internal fun windowChoiceLines(windows: List<WindowInfo>): List<String> =
    alignedLines(windows.map { info -> listOf(info.index.toString(), info.kind.wireName(), quoted(info.title)) })

internal fun windowJson(info: WindowInfo): JsonObject =
    jsonObjectOf(
        "index" to jsonNumber(info.index.toLong()),
        "title" to JsonString(info.title),
        "kind" to JsonString(info.kind.wireName()),
        "bounds" to boundsJson(info.bounds),
        "scale" to JsonNumber(info.scale),
        "states" to JsonArray(orderedStates(info.states).map { state -> JsonString(state.wireName()) }),
        "owner" to jsonNumberOrNull(info.ownerIndex?.toLong()),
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
