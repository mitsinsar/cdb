package com.mitsinsar.cdb.inspector.server

import com.mitsinsar.cdb.inspector.InspectorSetup
import com.mitsinsar.cdb.inspector.LIVE_REFRESH_INTERVAL_MS
import com.mitsinsar.cdb.inspector.WindowListing
import com.mitsinsar.cdb.inspector.view.windowListingJson
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import java.net.HttpURLConnection
import java.net.URLDecoder

internal const val API_PREFIX = "/api/"
internal const val PAGE_ROUTE = "/"
internal const val SESSION_ROUTE = "${API_PREFIX}session"
internal const val SNAPSHOT_ROUTE = "${API_PREFIX}snapshot"
internal const val WINDOWS_ROUTE = "${API_PREFIX}windows"

internal fun isApiPath(path: String): Boolean = path.startsWith(API_PREFIX)

internal fun pageRouteOf(fileName: String): String = if (fileName == HTML_FILE) PAGE_ROUTE else PAGE_ROUTE + fileName

internal class ApiRoutes(
    private val setup: InspectorSetup,
    private val page: PageFiles,
) {
    private val snapshotRoute = SnapshotRoute(setup)

    fun answer(
        path: String,
        rawQuery: String?,
    ): Answer {
        val file = page.byRoute[path] ?: return apiAnswer(path, rawQuery)
        return Answer(HttpURLConnection.HTTP_OK, file.contentType, file.text)
    }

    private fun apiAnswer(
        path: String,
        rawQuery: String?,
    ): Answer =
        when (path) {
            SESSION_ROUTE -> jsonAnswer(sessionJson())
            SNAPSHOT_ROUTE -> snapshotRoute.answer(queryValue(rawQuery, WINDOW_PARAMETER))
            WINDOWS_ROUTE -> jsonAnswer(windowListingJson(listingOrUnavailable()))
            else -> errorAnswer(HttpURLConnection.HTTP_NOT_FOUND, ServerText.notFound(path))
        }

    private fun listingOrUnavailable(): WindowListing =
        runCatching { setup.source.windows() }
            .getOrElse { error -> WindowListing.Unavailable(ServerText.internalFailure(error)) }

    private fun sessionJson(): JsonObject =
        JsonObject(
            mapOf(
                "app" to JsonString(setup.session.appName),
                "liveIntervalMs" to JsonNumber(LIVE_REFRESH_INTERVAL_MS.toDouble()),
                "liveInterval" to JsonString(ServerText.liveInterval(LIVE_REFRESH_INTERVAL_MS)),
            ),
        )
}

private fun queryValue(
    rawQuery: String?,
    name: String,
): String? =
    rawQuery
        ?.split('&')
        ?.map { pair -> pair.substringBefore('=') to pair.substringAfter('=', missingDelimiterValue = "") }
        ?.firstOrNull { (key, _) -> key == name }
        ?.let { (_, value) -> URLDecoder.decode(value, Charsets.UTF_8) }
