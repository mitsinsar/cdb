package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assumptions.assumeTrue

// Windows ends a terminated process at once, so its shutdown hooks never run there.
fun assumeTerminationRunsShutdownHooks() {
    assumeTrue(
        ProcessHandle.current().supportsNormalTermination(),
        "This system cannot ask a process to stop, so no shutdown hook runs",
    )
}
