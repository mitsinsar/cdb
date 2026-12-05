package com.mitsinsar.cdb.client.connection

import com.mitsinsar.cdb.protocol.request.LONGEST_STEP_SETTLE_MS

internal fun inputReadTimeout(stepCount: Int): Long =
    REQUEST_TIMEOUT_MS + stepCount * (LONGEST_STEP_SETTLE_MS + INPUT_STEP_SENDING_MS)
