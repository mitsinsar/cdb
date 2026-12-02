package dev.cdb.inspector.server

import dev.cdb.inspector.InspectorSetup
import dev.cdb.inspector.LIVE_REFRESH_INTERVAL_MS
import dev.cdb.inspector.view.windowListingJson
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import java.net.HttpURLConnection
import java.net.URLDecoder

internal const val API_PREFIX = "/api/"
internal const val PAGE_ROUTE = "/"
internal const val STYLESHEET_ROUTE = "/inspector.css"
internal const val SCRIPT_ROUTE = "/inspector.js"
internal const val SESSION_ROUTE = "${API_PREFIX}session"
internal const val SNAPSHOT_ROUTE = "${API_PREFIX}snapshot"
internal const val WINDOWS_ROUTE = "${API_PREFIX}windows"

internal fun isApiPath(path: String): Boolean = path.startsWith(API_PREFIX)

internal class ApiRoutes(
    private val setup: InspectorSetup,
    private val page: PageFiles,
) {
    private val snapshotRoute = SnapshotRoute(setup)

    fun answer(
        path: String,
        rawQuery: String?,
    ): Answer =
        when (path) {
            PAGE_ROUTE -> Answer(HttpURLConnection.HTTP_OK, HTML_CONTENT_TYPE, page.html)
            STYLESHEET_ROUTE -> Answer(HttpURLConnection.HTTP_OK, CSS_CONTENT_TYPE, page.stylesheet)
            SCRIPT_ROUTE -> Answer(HttpURLConnection.HTTP_OK, SCRIPT_CONTENT_TYPE, page.script)
            SESSION_ROUTE -> jsonAnswer(sessionJson())
            SNAPSHOT_ROUTE -> snapshotRoute.answer(queryValue(rawQuery, WINDOW_PARAMETER))
            WINDOWS_ROUTE -> jsonAnswer(windowListingJson(setup.source.windows()))
            else -> errorAnswer(HttpURLConnection.HTTP_NOT_FOUND, ServerText.notFound(path))
        }

    private fun sessionJson(): JsonObject =
        JsonObject(
            mapOf(
                "app" to JsonString(setup.session.appName),
                "liveIntervalMs" to JsonNumber(LIVE_REFRESH_INTERVAL_MS.toDouble()),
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
