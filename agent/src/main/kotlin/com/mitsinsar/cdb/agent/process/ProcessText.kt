package com.mitsinsar.cdb.agent.process

internal object ProcessText {
    const val NO_MANAGEMENT =
        "This app's Java runtime has no java.management module, so cdb cannot read its memory, threads or CPU. " +
            "Add the module to the runtime (in Compose's nativeDistributions: modules(\"java.management\"))."
}
