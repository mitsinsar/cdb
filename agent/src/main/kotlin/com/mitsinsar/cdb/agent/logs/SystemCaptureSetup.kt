package com.mitsinsar.cdb.agent.logs

import java.time.Instant

internal fun systemCaptureSetup(): CaptureSetup =
    CaptureSetup(
        slots = CaptureSlots(SystemOutSlot, SystemErrSlot, { SystemRootHandlers }, SystemDefaultHandlerSlot),
        newTimer = ::ExecutorLeaseTimer,
        leaseMs = LOG_CAPTURE_LEASE_MS,
        clock = Instant::now,
    )
