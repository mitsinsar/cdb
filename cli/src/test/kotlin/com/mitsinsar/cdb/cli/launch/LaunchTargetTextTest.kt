package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.mcp.LAUNCH_PARAMETERS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LaunchTargetTextTest {
    @Test
    fun `reads right when only the arguments name is given`() {
        val message = LaunchTargetText.argAndJavaNeedJar(LAUNCH_PARAMETERS)

        assertEquals("Give \"args\" only with \"jar\", or with \"classpath\" and \"main\".", message)
    }

    @Test
    fun `reads right when the arguments and java names are given`() {
        val message = LaunchTargetText.argAndJavaNeedJar(LAUNCH_FLAGS)

        assertEquals("Give --arg and --java only with --jar, or with --classpath and --main.", message)
    }

    @Test
    fun `names the bundle parameter among the targets an argument goes with`() {
        val meaning = LaunchTargetText.argMeaning(LAUNCH_PARAMETERS)

        assertEquals("Argument passed to the app, with \"jar\", \"main\", \"gradle\" or \"bundle\".", meaning)
    }

    @Test
    fun `names a packaged app among the targets an argument goes with on the command line`() {
        val meaning = LaunchTargetText.argMeaning(LAUNCH_FLAGS)

        assertEquals("Argument passed to the app, with --jar, --main, --gradle or a packaged app.", meaning)
    }
}
