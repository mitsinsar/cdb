package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.Cdb
import com.mitsinsar.cdb.client.CdbApp
import com.mitsinsar.cdb.client.ConnectOptions
import java.nio.file.Path
import java.time.Duration

private val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(30)

fun <T> withConnectedSample(
    sample: SampleAppBuild,
    cdbHome: Path,
    use: (CdbApp) -> T,
): T = withConnectedSample(SampleLaunch(sample, cdbHome), use)

fun <T> withConnectedSample(
    launch: SampleLaunch,
    use: (CdbApp) -> T,
): T =
    withHookedSample(launch) { process ->
        val options = ConnectOptions().withHome(launch.cdbHome).withTimeout(CONNECT_TIMEOUT)
        use(Cdb.connect(process.portFile.pid.toString(), options))
    }
