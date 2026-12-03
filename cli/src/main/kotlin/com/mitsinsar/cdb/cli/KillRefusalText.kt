package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.kill.KillNames

internal object KillRefusalText {
    fun forceWithNoForce(names: KillNames): String = "Give at most one of ${names.force} and ${names.noForce}."

    fun forceWithTimeout(names: KillNames): String =
        "${names.force} stops the app at once without asking it to quit, so it takes no ${names.timeout}."

    fun allWithApp(names: KillNames): String =
        "${names.all} stops every app, so it cannot be combined with ${names.app}."
}
