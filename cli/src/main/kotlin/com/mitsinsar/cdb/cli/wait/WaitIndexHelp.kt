package com.mitsinsar.cdb.cli.wait

internal fun waitIndexHelp(
    changesName: String,
    goneName: String,
): String =
    "Which match to wait for, or to watch with $changesName, when several match, counting from 0. " +
        "Not with $goneName."
