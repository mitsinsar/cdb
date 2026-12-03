package com.mitsinsar.cdb.inspector.server

internal data class PageFile(
    val contentType: String,
    val text: String,
)

internal data class PageFiles(
    val byRoute: Map<String, PageFile>,
)
