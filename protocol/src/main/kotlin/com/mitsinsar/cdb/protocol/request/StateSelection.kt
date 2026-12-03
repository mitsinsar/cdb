package com.mitsinsar.cdb.protocol.request

sealed interface StateSelection {
    data object All : StateSelection

    data class Named(
        val name: String,
    ) : StateSelection
}
