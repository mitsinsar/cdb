package dev.cdb.cli.mcp

import dev.cdb.cli.gesture.TapTargetNames
import dev.cdb.cli.kill.KillNames
import dev.cdb.cli.launch.LaunchTargetNames
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.cli.text.quoted
import dev.cdb.cli.wait.ConditionNames
import dev.cdb.mcp.tools.cdb.ParameterName

private val textSelector =
    SelectorNames(
        quoted(ParameterName.TEXT),
        quoted(ParameterName.TAG),
        quoted(ParameterName.CONTAINS),
        quoted(ParameterName.INDEX),
    )

internal val TAP_PARAMETERS = TapTargetNames(textSelector, quoted(ParameterName.AT))

internal val INTO_PARAMETERS =
    SelectorNames(
        quoted(ParameterName.INTO),
        quoted(ParameterName.INTO_TAG),
        quoted(ParameterName.CONTAINS),
        quoted(ParameterName.INDEX),
    )

internal val ON_PARAMETERS =
    SelectorNames(
        quoted(ParameterName.ON),
        quoted(ParameterName.ON_TAG),
        quoted(ParameterName.CONTAINS),
        quoted(ParameterName.INDEX),
    )

internal val WAIT_PARAMETERS =
    ConditionNames(
        textSelector,
        quoted(ParameterName.GONE),
        quoted(ParameterName.CHANGES),
        quoted(ParameterName.IDLE),
    )

internal val LAUNCH_PARAMETERS =
    LaunchTargetNames(
        jar = quoted(ParameterName.JAR),
        classpath = quoted(ParameterName.CLASSPATH),
        main = quoted(ParameterName.MAIN),
        command = quoted(ParameterName.COMMAND),
        args = quoted(ParameterName.ARGS),
        java = null,
    )

internal val KILL_PARAMETERS =
    KillNames(
        app = quoted(ParameterName.APP),
        all = quoted(ParameterName.ALL),
        timeout = quoted(ParameterName.TIMEOUT_MS),
        force = quoted(ParameterName.FORCE),
        noForce = quoted(ParameterName.NO_FORCE),
    )
