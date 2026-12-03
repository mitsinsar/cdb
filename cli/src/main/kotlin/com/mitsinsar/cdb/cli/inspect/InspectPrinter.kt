package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.output.jsonNumber
import com.mitsinsar.cdb.cli.output.jsonObjectOf
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString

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
