package com.mitsinsar.cdb.cli.launch.bundle

private const val INSTRUMENT_MODULE = "java.instrument"

internal fun lacksInstrument(runtime: RuntimeRelease?): Boolean {
    val modules = runtime?.modules ?: return false
    return INSTRUMENT_MODULE !in modules
}
