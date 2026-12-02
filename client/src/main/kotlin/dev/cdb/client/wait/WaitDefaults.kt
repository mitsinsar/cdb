package dev.cdb.client.wait

import dev.cdb.client.InternalCdbApi

@InternalCdbApi
const val DEFAULT_WAIT_TIMEOUT_MS = 10_000L

@InternalCdbApi
const val DEFAULT_WAIT_POLL_MS = 100L

@InternalCdbApi
const val DEFAULT_WAIT_QUIET_FOR_MS = 300L
