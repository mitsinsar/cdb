package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.discovery.CdbHome
import java.nio.file.Path
import java.time.Duration

/**
 * [home] is the cdb folder the agents write their port files to; by default the CLI's, honouring `CDB_HOME`.
 * [timeout] is how long [Cdb.connect] waits for a matching app to appear; by default it does not wait.
 */
class ConnectOptions private constructor(
    val home: Path,
    val timeout: Duration,
) {
    constructor() : this(CdbHome.resolve(), Duration.ZERO)

    fun withHome(home: Path): ConnectOptions = ConnectOptions(home, timeout)

    fun withTimeout(timeout: Duration): ConnectOptions = ConnectOptions(home, timeout)
}
