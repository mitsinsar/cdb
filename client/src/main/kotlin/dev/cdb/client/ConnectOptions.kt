package dev.cdb.client

import dev.cdb.client.discovery.CdbHome
import java.nio.file.Path
import java.time.Duration

/**
 * [home] is the cdb folder the agents write their port files to; by default the CLI's, honouring `CDB_HOME`.
 * [timeout] is how long [Cdb.connect] waits for a matching app to appear.
 */
data class ConnectOptions
    @JvmOverloads
    constructor(
        val home: Path = CdbHome.resolve(),
        val timeout: Duration = Duration.ZERO,
    )
