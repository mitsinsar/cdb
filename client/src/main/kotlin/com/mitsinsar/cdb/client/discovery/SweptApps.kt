package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.protocol.discovery.PortFile

@InternalCdbApi
data class SweptApps(
    val live: List<PortFile>,
    val removedCount: Int,
)
