package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.WindowListing
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.window.WindowInfo

internal const val LISTED_STATE = "listed"
internal const val UNAVAILABLE_STATE = "unavailable"

internal fun windowListingJson(listing: WindowListing): JsonObject =
    when (listing) {
        is WindowListing.Listed -> listedJson(listing.windows)
        is WindowListing.Unavailable -> messageJson(UNAVAILABLE_STATE, listing.message)
    }

private fun listedJson(windows: List<WindowInfo>): JsonObject =
    JsonObject(mapOf("state" to JsonString(LISTED_STATE), "windows" to JsonArray(windows.map(::windowInfoJson))))

private fun windowInfoJson(window: WindowInfo): JsonObject =
    JsonObject(
        mapOf(
            "index" to JsonNumber(window.index.toDouble()),
            "title" to JsonString(window.title),
            "kind" to JsonString(window.kind.wireName()),
        ),
    )
