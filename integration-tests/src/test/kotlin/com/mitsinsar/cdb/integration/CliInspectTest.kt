package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.io.ByteArrayInputStream
import java.net.ConnectException
import java.net.InetAddress
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Path
import java.util.Base64
import javax.imageio.ImageIO

private const val TOKEN_MARKER = "#token="
private const val TOKEN_HEADER = "X-Cdb-Token"
private const val SNAPSHOT_PATH = "/api/snapshot"
private const val WINDOWS_PATH = "/api/windows"
private const val HTTP_OK = 200
private const val HTTP_FORBIDDEN = 403
private const val INCREMENT_LINE_START = "push button \"Increment\""
private const val RENAME_LINE_START = "label \"Rename\""
private const val LAYER_PROPERTY = "Layer"
private const val FIRST_POPUP_LAYER_TEXT = "popup layer 1"
private const val FULL_AREA = 100.0
private const val SECURITY_POLICY =
    "default-src 'none'; script-src 'self'; style-src 'self'; img-src data:; connect-src 'self'; " +
        "base-uri 'none'; form-action 'none'; frame-ancestors 'none'"

private data class InspectorAddress(
    val port: Int,
    val token: String,
)

class CliInspectTest {
    private val httpClient: HttpClient = HttpClient.newHttpClient()

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `serves the page with its security policy`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val page = withInspector(sample, cdbHome) { inspector -> get(inspector, "/", token = null) }

        assertEquals(HTTP_OK, page.statusCode())
        assertTrue(headerOf(page, "Content-Type").startsWith("text/html"), "${page.headers()}")
        assertEquals(SECURITY_POLICY, headerOf(page, "Content-Security-Policy"))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses the api without the token`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val answer = withInspector(sample, cdbHome) { inspector -> get(inspector, SNAPSHOT_PATH, token = null) }

        assertEquals(HTTP_FORBIDDEN, answer.statusCode())
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `captures the sample with its tree`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val snapshot = withInspector(sample, cdbHome) { inspector -> apiJsonOf(inspector, SNAPSHOT_PATH) }

        assertEquals(JsonString("captured"), snapshot.fields["state"], "Snapshot state")
        val image = snapshot.fields["image"] as JsonObject
        val png = ImageIO.read(ByteArrayInputStream(Base64.getDecoder().decode(textOf(image, "pngBase64"))))
        assertEquals(png.width, decimalOf(image, "width").toInt())
        assertEquals(png.height, decimalOf(image, "height").toInt())
        assertTrue(isWithinPicture(areaOf(incrementRowOf(snapshot))), "Increment row: ${incrementRowOf(snapshot)}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `picks increment at its centre`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val snapshot = withInspector(sample, cdbHome) { inspector -> apiJsonOf(inspector, SNAPSHOT_PATH) }

        val increment = incrementRowOf(snapshot)
        assertEquals(increment.fields["id"], pickedAtCentreOf(snapshot, increment))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `picks the menu item over the button beneath`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val snapshot =
            withAppInspector(sample, cdbHome) { app, startInspector ->
                openActionsMenu(app)
                startInspector { inspector -> apiJsonOf(inspector, SNAPSHOT_PATH) }
            }

        val rename = rowsOf(snapshot).first { row -> textOf(row, "line").startsWith(RENAME_LINE_START) }
        assertEquals(rename.fields["id"], pickedAtCentreOf(snapshot, rename))
        assertTrue(propertiesOf(rename).contains(LAYER_PROPERTY to FIRST_POPUP_LAYER_TEXT), "Rename row: $rename")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `picks increment at its centre beside the open menu`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val snapshot =
            withAppInspector(sample, cdbHome) { app, startInspector ->
                openActionsMenu(app)
                startInspector { inspector -> apiJsonOf(inspector, SNAPSHOT_PATH) }
            }

        val increment = incrementRowOf(snapshot)
        assertEquals(increment.fields["id"], pickedAtCentreOf(snapshot, increment))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the sample's window`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val listing = withInspector(sample, cdbHome) { inspector -> apiJsonOf(inspector, WINDOWS_PATH) }

        assertEquals(JsonString("listed"), listing.fields["state"], "Listing: $listing")
        val windows = (listing.fields["windows"] as JsonArray).items.map { window -> window as JsonObject }
        assertEquals(listOf(SAMPLE_WINDOW_TITLE), windows.map { window -> textOf(window, "title") })
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `closes its port when stopped`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val port = withInspector(sample, cdbHome) { inspector -> inspector.port }

        assertThrows(ConnectException::class.java) { Socket(InetAddress.getLoopbackAddress(), port).close() }
    }

    private fun <T> withInspector(
        sample: SampleAppBuild,
        cdbHome: Path,
        use: (InspectorAddress) -> T,
    ): T = withAppInspector(sample, cdbHome) { _, startInspector -> startInspector(use) }

    private fun <T> withAppInspector(
        sample: SampleAppBuild,
        cdbHome: Path,
        use: (SampleAppProcess, startInspector: ((InspectorAddress) -> T) -> T) -> T,
    ): T =
        withSearchField(sample, cdbHome) { app ->
            use(app) { useInspector ->
                InspectProcess.start(cdbHome, app.portFile.pid).use { process ->
                    useInspector(inspectorAddressOf(parseObject(process.awaitFirstLine())))
                }
            }
        }

    private fun pickedAtCentreOf(
        snapshot: JsonObject,
        row: JsonObject,
    ): JsonValue {
        val (centreLeft, centreTop) = centreOf(areaOf(row))
        return (snapshot.fields["hitOrder"] as JsonArray).items.first { id ->
            areaContains(areaOf(rowWithId(snapshot, id)), centreLeft, centreTop)
        }
    }

    private fun propertiesOf(row: JsonObject): List<Pair<String, String>> =
        (row.fields["properties"] as JsonArray).items.map { property ->
            val (label, value) = (property as JsonArray).items.map { part -> (part as JsonString).value }
            label to value
        }

    private fun inspectorAddressOf(printed: JsonObject): InspectorAddress =
        InspectorAddress(decimalOf(printed, "port").toInt(), textOf(printed, "url").substringAfter(TOKEN_MARKER))

    private fun get(
        inspector: InspectorAddress,
        path: String,
        token: String?,
    ): HttpResponse<String> {
        val request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:${inspector.port}$path"))
        token?.let { value -> request.header(TOKEN_HEADER, value) }
        return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }

    private fun headerOf(
        answer: HttpResponse<String>,
        name: String,
    ): String = answer.headers().firstValue(name).orElse("")

    private fun apiJsonOf(
        inspector: InspectorAddress,
        path: String,
    ): JsonObject = parseObject(get(inspector, path, inspector.token).body())

    private fun rowsOf(snapshot: JsonObject): List<JsonObject> =
        (snapshot.fields["nodes"] as JsonArray).items.map { row -> row as JsonObject }

    private fun incrementRowOf(snapshot: JsonObject): JsonObject =
        rowsOf(snapshot).first { row -> textOf(row, "line").startsWith(INCREMENT_LINE_START) }

    private fun rowWithId(
        snapshot: JsonObject,
        id: JsonValue,
    ): JsonObject = rowsOf(snapshot).first { row -> row.fields["id"] == id }

    private fun areaOf(row: JsonObject): PictureArea {
        val area = row.fields["area"] as JsonObject
        return PictureArea(
            left = decimalOf(area, "left"),
            top = decimalOf(area, "top"),
            width = decimalOf(area, "width"),
            height = decimalOf(area, "height"),
        )
    }

    private fun isWithinPicture(area: PictureArea): Boolean =
        area.left >= 0 && area.top >= 0 && area.width > 0 && area.height > 0 &&
            area.left + area.width <= FULL_AREA && area.top + area.height <= FULL_AREA

    private fun centreOf(area: PictureArea): Pair<Double, Double> =
        area.left + area.width / 2 to area.top + area.height / 2

    private fun areaContains(
        area: PictureArea,
        left: Double,
        top: Double,
    ): Boolean = left in area.left..(area.left + area.width) && top in area.top..(area.top + area.height)

    private fun decimalOf(
        json: JsonObject,
        field: String,
    ): Double = (json.fields[field] as JsonNumber).value

    private fun textOf(
        json: JsonObject,
        field: String,
    ): String = (json.fields[field] as JsonString).value

    private data class PictureArea(
        val left: Double,
        val top: Double,
        val width: Double,
        val height: Double,
    )
}
