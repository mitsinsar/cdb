package com.mitsinsar.cdb.cli.launch

internal data class BuiltProcess(
    val command: List<String>,
    val environment: Map<String, String?>,
)
