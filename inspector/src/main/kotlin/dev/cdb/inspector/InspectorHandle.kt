package dev.cdb.inspector

interface InspectorHandle : AutoCloseable {
    val url: String
    val port: Int
}
