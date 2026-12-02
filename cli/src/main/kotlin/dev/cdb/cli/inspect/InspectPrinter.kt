package dev.cdb.cli.inspect

import dev.cdb.cli.output.jsonNumber
import dev.cdb.cli.output.jsonObjectOf
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString

internal data class InspectedAddress(
    val url: String,
    val port: Int,
    val app: PortFile,
)

internal object InspectPrinter {
    fun text(address: InspectedAddress): String = address.url

    fun json(address: InspectedAddress): JsonObject =
        jsonObjectOf(
            "url" to JsonString(address.url),
            "port" to jsonNumber(address.port.toLong()),
            "app" to JsonString(address.app.name),
            "pid" to jsonNumber(address.app.pid),
        )
}
