package com.mitsinsar.cdb.cli.attach

internal sealed interface JvmListing {
    data class Listed(
        val jvms: List<AttachableJvm>,
    ) : JvmListing

    data object AttachUnavailable : JvmListing
}

internal fun jvmsOrEmpty(listing: JvmListing): List<AttachableJvm> =
    when (listing) {
        is JvmListing.Listed -> listing.jvms
        JvmListing.AttachUnavailable -> emptyList()
    }
